package net.cozy.nukemod.powerarmor;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.item.PlutoniumItems;
import net.cozy.nukemod.materials.WastelandMaterials;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.Advancement;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Supplier;

/**
 * A suit of power armor with nobody in it. Players climb into it with the use button, and leave it standing
 * where they climb out. The ones in the wasteland are wrecks that have to be repaired first.
 */
public class PowerArmorSuit extends Entity {

    /** What it takes to repair a wreck. */
    private record Need(Supplier<Item> item, int count) {
    }

    // --- Tune these to taste ---
    private static final List<Need> REPAIRS = List.of(new Need(WastelandMaterials.SCRAP_METAL, 16),
            new Need(WastelandMaterials.LEAD_INGOT, 8), new Need(PlutoniumItems.PLUTONIUM_INGOT, 4));
    private static final int SCRAP_REPAIRS = 20;  // of the 100 percent that each piece has
    private static final int HITS = 4;            // to take it apart
    private static final int HIT_MEMORY = 40;     // ticks

    static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final EntityDataAccessor<ItemStack> HEAD = SynchedEntityData.defineId(PowerArmorSuit.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> CHEST = SynchedEntityData.defineId(PowerArmorSuit.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> LEGS = SynchedEntityData.defineId(PowerArmorSuit.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> FEET = SynchedEntityData.defineId(PowerArmorSuit.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Boolean> WRECKED = SynchedEntityData.defineId(PowerArmorSuit.class, EntityDataSerializers.BOOLEAN);

    private final int[] repaired = new int[REPAIRS.size()];
    private int hits;
    private int lastHit;

    public PowerArmorSuit(EntityType<? extends PowerArmorSuit> type, Level level) {
        super(type, level);
    }

    /** Makes this one of the wrecks that are found in the wasteland. */
    public void wreck() {
        fill();
        entityData.set(WRECKED, true);
    }

    private void fill() {
        for (EquipmentSlot slot : SLOTS) setPiece(slot, new ItemStack(PowerArmorItems.piece(slot)));
    }

    boolean isWrecked() {
        return entityData.get(WRECKED);
    }

    ItemStack getPiece(EquipmentSlot slot) {
        return entityData.get(accessor(slot));
    }

    private void setPiece(EquipmentSlot slot, ItemStack stack) {
        entityData.set(accessor(slot), stack);
    }

    private static EntityDataAccessor<ItemStack> accessor(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> HEAD;
            case CHEST -> CHEST;
            case LEGS -> LEGS;
            default -> FEET;
        };
    }

    // ---------------------------------------------------------------- climbing in and out

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || player.isSpectator()) return InteractionResult.PASS;
        if (player instanceof ServerPlayer user && isAlive()) {
            ItemStack held = user.getItemInHand(hand);
            if (isWrecked()) repairWreck(user, held);
            else if (!addPiece(user, held) && !mend(user, held)) climbIn(user);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    private void climbIn(ServerPlayer player) {
        for (EquipmentSlot slot : SLOTS) {
            ItemStack piece = getPiece(slot);
            if (piece.isEmpty()) continue;
            ItemStack old = player.getItemBySlot(slot).copy();
            player.setItemSlot(slot, piece.copy());
            setPiece(slot, ItemStack.EMPTY);
            if (!old.isEmpty() && !player.getInventory().add(old)) player.drop(old, false);
        }
        player.teleportTo(getX(), getY(), getZ());
        sound(SoundEvents.PISTON_CONTRACT, 0.7f);
        discard();

        boolean noPower = !player.isCreative() && PowerArmor.countCells(player) == 0
                && PowerArmorItem.getEnergy(player.getItemBySlot(EquipmentSlot.CHEST)) == 0;
        player.displayClientMessage(noPower ? Component.translatable("message.nukemod.power_armor.no_power").withStyle(ChatFormatting.RED)
                : Component.translatable("message.nukemod.power_armor.exit", Component.keybind(PowerArmor.KEY)), true);
        if (!PowerArmor.isComplete(player)) return;
        Advancement advancement = player.server.getAdvancements().getAdvancement(new ResourceLocation(NukeMod.MOD_ID, "war/power_armor"));
        if (advancement != null) player.getAdvancements().award(advancement, "worn");
    }

    /** Leaves the pieces that the player wears standing where they are, and puts the player behind them. */
    static void climbOut(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || player.isPassenger()) return;
        PowerArmorSuit suit = new PowerArmorSuit(PowerArmorItems.SUIT.get(), player.level());
        boolean any = false;
        for (EquipmentSlot slot : SLOTS) {
            ItemStack worn = player.getItemBySlot(slot);
            if (!(worn.getItem() instanceof PowerArmorItem)) continue;
            suit.setPiece(slot, worn.copy());
            any = true;
        }
        if (!any) return;
        suit.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0);
        if (!player.level().addFreshEntity(suit)) return;
        for (EquipmentSlot slot : SLOTS) {
            if (player.getItemBySlot(slot).getItem() instanceof PowerArmorItem) player.setItemSlot(slot, ItemStack.EMPTY);
        }

        Vec3 back = Vec3.directionFromRotation(0, player.getYRot()).scale(-1.1);
        if (player.level().noCollision(player, player.getBoundingBox().expandTowards(back))) {
            player.teleportTo(player.getX() + back.x, player.getY(), player.getZ() + back.z);
        }
        suit.sound(SoundEvents.PISTON_EXTEND, 0.7f);
    }

    // ---------------------------------------------------------------- repairs

    private void repairWreck(ServerPlayer player, ItemStack held) {
        for (int i = 0; i < repaired.length; i++) {
            Need need = REPAIRS.get(i);
            int count = Math.min(held.getCount(), need.count - repaired[i]);
            if (!held.is(need.item.get()) || count <= 0) continue;
            repaired[i] += count;
            if (!player.isCreative()) held.shrink(count);
            sound(SoundEvents.ANVIL_USE, 1.2f);
        }

        MutableComponent missing = Component.empty();
        boolean done = true;
        for (int i = 0; i < repaired.length; i++) {
            Need need = REPAIRS.get(i);
            if (repaired[i] >= need.count) continue;
            if (!done) missing.append(", ");
            missing.append(need.count - repaired[i] + " ").append(need.item.get().getDescription());
            done = false;
        }
        if (!done) {
            player.displayClientMessage(Component.translatable("message.nukemod.power_armor.needs", missing).withStyle(ChatFormatting.GOLD), true);
            return;
        }
        entityData.set(WRECKED, false);
        sound(SoundEvents.BEACON_ACTIVATE, 1.2f);
        player.displayClientMessage(Component.translatable("message.nukemod.power_armor.repaired").withStyle(ChatFormatting.GREEN), true);
    }

    private boolean addPiece(ServerPlayer player, ItemStack held) {
        if (!(held.getItem() instanceof PowerArmorItem piece) || !getPiece(piece.getEquipmentSlot()).isEmpty()) return false;
        setPiece(piece.getEquipmentSlot(), held.copyWithCount(1));
        if (!player.isCreative()) held.shrink(1);
        sound(SoundEvents.ARMOR_EQUIP_NETHERITE, 1);
        return true;
    }

    // One scrap metal repairs every piece a little
    private boolean mend(ServerPlayer player, ItemStack held) {
        if (!held.is(WastelandMaterials.SCRAP_METAL.get())) return false;
        boolean mended = false;
        for (EquipmentSlot slot : SLOTS) {
            ItemStack piece = getPiece(slot).copy();
            if (!piece.isDamaged()) continue;
            piece.setDamageValue(piece.getDamageValue() - piece.getMaxDamage() * SCRAP_REPAIRS / 100);
            setPiece(slot, piece);
            mended = true;
        }
        if (mended) {
            if (!player.isCreative()) held.shrink(1);
            sound(SoundEvents.ANVIL_USE, 1.4f);
        }
        return mended;
    }

    private void sound(SoundEvent sound, float pitch) {
        level().playSound(null, blockPosition(), sound, SoundSource.PLAYERS, 0.8f, pitch);
    }

    // ---------------------------------------------------------------- being there

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        setDeltaMovement(getDeltaMovement().add(0, -0.04, 0));
        move(MoverType.SELF, getDeltaMovement());
        setDeltaMovement(getDeltaMovement().multiply(0.6, 0.98, 0.6));
        if (hits > 0 && tickCount - lastHit > HIT_MEMORY) hits = 0;
    }

    /** Only a player can take it apart, by hitting it a few times in a row. Nobody can take a wreck with them. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved() || !(source.getEntity() instanceof Player player)) return false;
        if (player.isCreative()) {
            discard();
            return true;
        }
        sound(SoundEvents.ANVIL_PLACE, 1.6f);
        if (isWrecked()) return false;
        lastHit = tickCount;
        if (++hits < HITS) return true;
        for (EquipmentSlot slot : SLOTS) spawnAtLocation(getPiece(slot));
        discard();
        return true;
    }

    @Override
    public boolean ignoreExplosion() {
        return true;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    protected MovementEmission getMovementEmission() {
        return MovementEmission.NONE;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(HEAD, ItemStack.EMPTY);
        entityData.define(CHEST, ItemStack.EMPTY);
        entityData.define(LEGS, ItemStack.EMPTY);
        entityData.define(FEET, ItemStack.EMPTY);
        entityData.define(WRECKED, false);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        ListTag pieces = new ListTag();
        for (EquipmentSlot slot : SLOTS) pieces.add(getPiece(slot).save(new CompoundTag()));
        tag.put("Pieces", pieces);
        tag.putBoolean("Wrecked", isWrecked());
        tag.putIntArray("Repaired", repaired);
    }

    // One that is summoned without saying what it has is complete
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("Pieces", Tag.TAG_LIST)) {
            ListTag pieces = tag.getList("Pieces", Tag.TAG_COMPOUND);
            for (int i = 0; i < SLOTS.length; i++) setPiece(SLOTS[i], ItemStack.of(pieces.getCompound(i)));
        } else {
            fill();
        }
        entityData.set(WRECKED, tag.getBoolean("Wrecked"));
        int[] saved = tag.getIntArray("Repaired");
        System.arraycopy(saved, 0, repaired, 0, Math.min(saved.length, repaired.length));
    }
}
