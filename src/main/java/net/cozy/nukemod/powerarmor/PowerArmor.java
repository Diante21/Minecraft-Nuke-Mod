package net.cozy.nukemod.powerarmor;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.labs.LabItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** What a complete suit of power armor does for its wearer, and the power that takes. */
@Mod.EventBusSubscriber(modid = NukeMod.MOD_ID)
public final class PowerArmor {

    // --- Tune these to taste ---
    static final int CELL = 240;                     // seconds of walking on one energy cell
    private static final int SPRINT_COST = 2;        // times as much as walking. Standing still is free
    private static final double STRENGTH = 5;        // added to attack damage
    private static final double STEADINESS = 0.8;    // share of knockback it stops
    private static final double STEP = 0.4;          // blocks it steps up higher, enough for a full block
    private static final double DEAD_WEIGHT = -0.4;  // speed without power
    private static final float SLAM_HEIGHT = 4;      // blocks to fall before the landing hurts others
    private static final double SLAM_RADIUS = 4;
    private static final float MAX_SLAM = 20;
    private static final double STRIDE = 2.2;        // blocks between footsteps

    static final String KEY = "key.nukemod.power_armor";
    private static final UUID MODIFIER = UUID.fromString("b1f0a3a6-6f0e-4d0f-8a5b-0c7e6d1f9a42");

    /** What the server remembers about each wearer between ticks. */
    private static final class Wearer {
        Vec3 last;
        double moved;  // this second
        double stride; // since the last footstep
        boolean powered;
    }

    private static final Map<UUID, Wearer> WEARERS = new HashMap<>();

    private PowerArmor() {
    }

    /** Whether this is a whole suit, with no piece worn out. */
    static boolean isComplete(LivingEntity wearer) {
        for (ItemStack stack : wearer.getArmorSlots()) {
            if (!(stack.getItem() instanceof PowerArmorItem) || PowerArmorItem.isWornOut(stack)) return false;
        }
        return true;
    }

    /** Whether the suit is complete and running. In creative it doesn't need power. */
    static boolean isPowered(Player player) {
        return isComplete(player) && (player.isCreative() || PowerArmorItem.getEnergy(player.getItemBySlot(EquipmentSlot.CHEST)) > 0);
    }

    static int percent(int energy) {
        return Mth.ceil(energy * 100f / CELL);
    }

    static int countCells(Player player) {
        return player.getInventory().countItem(LabItems.ENERGY_CELL.get());
    }

    // ---------------------------------------------------------------- every tick

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (!player.isAlive() || player.isSpectator() || !isComplete(player)) {
            if (WEARERS.remove(player.getUUID()) != null) applyModifiers(player, false, false);
            return;
        }

        Wearer wearer = WEARERS.computeIfAbsent(player.getUUID(), id -> new Wearer());
        move(player, wearer);
        ItemStack chestplate = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!player.isCreative()) {
            if (player.tickCount % 20 == 0) {
                if (wearer.moved > 0.3) spend(chestplate, player.isSprinting() ? SPRINT_COST : 1);
                wearer.moved = 0;
            }
            if (PowerArmorItem.getEnergy(chestplate) <= 0) loadCell(player, chestplate);
        }

        boolean powered = isPowered(player);
        if (wearer.powered && !powered) {
            player.displayClientMessage(Component.translatable("message.nukemod.power_armor.empty").withStyle(ChatFormatting.RED), true);
            player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1, 1.2f);
        }
        wearer.powered = powered;
        applyModifiers(player, powered, !powered);
    }

    // Counts how far the player went on foot, and makes the footsteps heavy
    private static void move(ServerPlayer player, Wearer wearer) {
        Vec3 now = player.position();
        double distance = wearer.last == null || player.isPassenger() ? 0 : now.subtract(wearer.last).horizontalDistance();
        wearer.last = now;
        if (distance > 3) return; // teleported
        wearer.moved += distance;
        if (!player.onGround() || player.isShiftKeyDown()) return;
        wearer.stride += distance;
        if (wearer.stride < STRIDE) return;
        wearer.stride = 0;
        player.level().playSound(null, player.blockPosition(), SoundEvents.IRON_GOLEM_STEP, SoundSource.PLAYERS, 0.5f, 0.75f);
    }

    private static void spend(ItemStack chestplate, int energy) {
        PowerArmorItem.setEnergy(chestplate, PowerArmorItem.getEnergy(chestplate) - energy);
    }

    private static void loadCell(ServerPlayer player, ItemStack chestplate) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!stack.is(LabItems.ENERGY_CELL.get())) continue;
            stack.shrink(1);
            PowerArmorItem.setEnergy(chestplate, CELL);
            player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.7f, 1.6f);
            return;
        }
    }

    private static void applyModifiers(Player player, boolean powered, boolean dead) {
        modify(player, Attributes.ATTACK_DAMAGE, powered, STRENGTH, AttributeModifier.Operation.ADDITION);
        modify(player, Attributes.KNOCKBACK_RESISTANCE, powered, STEADINESS, AttributeModifier.Operation.ADDITION);
        modify(player, ForgeMod.STEP_HEIGHT_ADDITION.get(), powered, STEP, AttributeModifier.Operation.ADDITION);
        modify(player, Attributes.MOVEMENT_SPEED, dead, DEAD_WEIGHT, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    private static void modify(Player player, Attribute attribute, boolean on, double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null || on == (instance.getModifier(MODIFIER) != null)) return;
        if (on) instance.addTransientModifier(new AttributeModifier(MODIFIER, "Power armor", amount, operation));
        else instance.removeModifier(MODIFIER);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        WEARERS.remove(event.getEntity().getUUID());
    }

    // ---------------------------------------------------------------- landing

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof Player player) || !isPowered(player)) return;
        event.setCanceled(true);
        float height = event.getDistance();
        if (height < SLAM_HEIGHT || !(player.level() instanceof ServerLevel level)) return;

        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(SLAM_RADIUS, 1, SLAM_RADIUS),
                entity -> entity instanceof Enemy && entity.isAlive() && entity.distanceToSqr(player) <= SLAM_RADIUS * SLAM_RADIUS)) {
            target.hurt(level.damageSources().playerAttack(player), Math.min(MAX_SLAM, height));
            target.knockback(0.8, player.getX() - target.getX(), player.getZ() - target.getZ());
        }
        BlockState ground = level.getBlockState(player.getOnPos());
        if (!ground.isAir()) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), player.getX(), player.getY() + 0.1, player.getZ(), 80, 1.6, 0.1, 1.6, 0.2);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.5f, 1.5f);
        level.playSound(null, player.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.4f, 0.6f);
        if (!player.isCreative()) spend(player.getItemBySlot(EquipmentSlot.CHEST), Mth.ceil(height / 3));
    }
}
