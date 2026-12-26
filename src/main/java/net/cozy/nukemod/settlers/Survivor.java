package net.cozy.nukemod.settlers;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.wasteland.ruins.HighwayNetwork;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.LookAtTradingPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TradeWithPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * The friendly people of the wasteland. Traders deal in scrap metal, guards shoot anything hostile,
 * and settlers have a word of advice. They live in walled settlements and never leave.
 */
public class Survivor extends AbstractVillager {

    public enum Role {
        COOK, DOCTOR, ARMS_DEALER, SCAVENGER, GUARD, SETTLER;

        boolean trades() {
            return this != GUARD && this != SETTLER;
        }

        String key() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    // --- Tune these to taste ---
    private static final int RESTOCK_TICKS = 12000;          // half a day
    private static final int GRUDGE_TICKS = 24000;           // how long nobody trades with someone who hurt one of them
    private static final double ALARM_RANGE = 48;
    private static final float DAMAGE_FROM_CREATURES = 0.4f; // so settlements last
    private static final int LINES = 17;                      // things settlers say, see en_us.json
    private static final int GUARD_LINES = 4;
    public static final int VARIANTS = 3;                    // settler outfits, see textures/entity/survivor_settler_*.png

    private static final EntityDataAccessor<Integer> ROLE = SynchedEntityData.defineId(Survivor.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(Survivor.class, EntityDataSerializers.INT);

    private boolean hasRole;
    private long restockAt;
    private UUID offender;
    private long grudgeUntil;
    private int lastLine = -1;

    public Survivor(EntityType<? extends Survivor> type, Level level) {
        super(type, level);
        if (getNavigation() instanceof GroundPathNavigation ground) ground.setCanOpenDoors(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30)
                .add(Attributes.MOVEMENT_SPEED, 0.5)
                .add(Attributes.FOLLOW_RANGE, 48);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ROLE, Role.SETTLER.ordinal());
        entityData.define(VARIANT, 0);
    }

    public Role getRole() {
        return Role.values()[Math.floorMod(entityData.get(ROLE), Role.values().length)];
    }

    public int getVariant() {
        return entityData.get(VARIANT);
    }

    /** Gives a new survivor a job and a place to stay near. */
    public void settle(Role role, BlockPos home, int radius) {
        entityData.set(VARIANT, random.nextInt(VARIANTS));
        restrictTo(home, radius);
        setRole(role);
        if (role == Role.GUARD) {
            setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(50);
            getAttribute(Attributes.ARMOR).setBaseValue(10);
            getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1); // or arrows push them off their towers
            setHealth(getMaxHealth());
        }
    }

    // ---------------------------------------------------------------- behavior

    // Goals depend on the job, which isn't known yet when a mob is created
    private void setRole(Role role) {
        entityData.set(ROLE, role.ordinal());
        if (hasRole || level().isClientSide) return;
        hasRole = true;

        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 0.5));
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 10));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
        if (role == Role.GUARD) {
            goalSelector.addGoal(1, new GuardShootGoal(this));
            targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Mob.class, 5, true, false,
                    enemy -> enemy instanceof Enemy && !enemy.isInvisible()));
            // Word gets around when something is in town
            targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Mob.class, 20, false, false,
                    enemy -> enemy instanceof Enemy && patrols() && isInTown(enemy)) {
                @Override
                protected AABB getTargetSearchArea(double range) {
                    return mob.getBoundingBox().inflate(ALARM_RANGE, 6, ALARM_RANGE);
                }
            });
            return;
        }
        goalSelector.addGoal(1, new TradeWithPlayerGoal(this));
        goalSelector.addGoal(1, new LookAtTradingPlayerGoal(this));
        if (role == Role.SETTLER) {
            goalSelector.addGoal(1, new PanicGoal(this, 0.7));
            goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Monster.class, 8, 0.6, 0.7));
            goalSelector.addGoal(3, new OpenDoorGoal(this, true));
            goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.4));
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount % 40 == 0 && getHealth() < getMaxHealth()) heal(1);
        if (getRole() == Role.GUARD && tickCount % 100 == 0 && getTarget() == null && hasRestriction()) returnToPost();
        long now = level().getGameTime();
        if (getRole().trades() && now >= restockAt) {
            if (!isTrading()) getOffers().forEach(MerchantOffer::resetUses);
            restockAt = now + RESTOCK_TICKS;
        }
    }

    private void returnToPost() {
        BlockPos post = getRestrictCenter();
        if (blockPosition().distSqr(post) <= (patrols() ? 4 : 12)) return;
        if (patrols() && getNavigation().moveTo(post.getX() + 0.5, post.getY(), post.getZ() + 0.5, 0.6)) return;
        teleportTo(post.getX() + 0.5, post.getY(), post.getZ() + 0.5); // nobody can walk back up a ladder
    }

    private boolean isInTown(LivingEntity enemy) {
        return level() instanceof ServerLevel level && level.structureManager().getStructureWithPieceAt(enemy.blockPosition(),
                ResourceKey.create(Registries.STRUCTURE, new ResourceLocation(NukeMod.MOD_ID, "settlement"))).isValid();
    }

    /** Guards on the ground go after what they can't see. Those on a tower have no room, and stay there. */
    boolean patrols() {
        return getRestrictRadius() > 1;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // Guards don't always watch where they shoot
        if (source.getEntity() instanceof Survivor) return false;
        if (source.getEntity() instanceof Mob) amount *= DAMAGE_FROM_CREATURES;
        boolean hurt = super.hurt(source, amount);
        if (hurt && source.getEntity() instanceof Player player && !player.isCreative() && !level().isClientSide) raiseAlarm(player);
        return hurt;
    }

    private void raiseAlarm(Player player) {
        for (Survivor survivor : level().getEntitiesOfClass(Survivor.class, getBoundingBox().inflate(ALARM_RANGE))) {
            survivor.offender = player.getUUID();
            survivor.grudgeUntil = level().getGameTime() + GRUDGE_TICKS;
            if (player.equals(survivor.getTradingPlayer())) survivor.stopTrading();
            if (survivor.getRole() == Role.GUARD) survivor.setTarget(player);
        }
    }

    private boolean hasGrudge(Player player) {
        return player.getUUID().equals(offender) && level().getGameTime() < grudgeUntil && !player.isCreative();
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !(target instanceof Survivor) && super.canAttack(target);
    }

    // ---------------------------------------------------------------- talking and trading

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!isAlive() || isTrading() || hand != InteractionHand.MAIN_HAND || player.isSecondaryUseActive()) {
            return super.mobInteract(player, hand);
        }
        if (level().isClientSide) return InteractionResult.SUCCESS;

        if (hasGrudge(player)) {
            playSound(SoundEvents.VILLAGER_NO, 1, getVoicePitch());
            say(player, Component.translatable("dialog.nukemod.grudge"));
        } else if (getRole().trades()) {
            setTradingPlayer(player);
            openTradingScreen(player, getDisplayName(), 1);
        } else {
            playSound(SoundEvents.VILLAGER_AMBIENT, 1, getVoicePitch());
            talk(player);
        }
        return InteractionResult.CONSUME;
    }

    private void talk(Player player) {
        boolean guard = getRole() == Role.GUARD;
        int lines = guard ? GUARD_LINES : LINES + 2; // the last two are directions
        int line = random.nextInt(lines);
        if (line == lastLine) line = (line + 1) % lines;
        lastLine = line;
        if (guard || line < LINES) {
            say(player, Component.translatable("dialog.nukemod." + (guard ? "guard." : "settler.") + (line + 1)));
        } else {
            giveDirections(player);
        }
    }

    // Finding cities can take a moment, so that happens in the background
    private void giveDirections(Player player) {
        if (!(level() instanceof ServerLevel level)) return;
        findDirections(level, blockPosition(), line -> say(player, line));
    }

    /** Works out where the nearest city is and passes on a sentence about it, a moment later. */
    public static void findDirections(ServerLevel level, BlockPos here, Consumer<Component> listener) {
        Util.backgroundExecutor().execute(() -> {
            HighwayNetwork network = HighwayNetwork.get(level);
            HighwayNetwork.Place city = network == null ? null : network.nearestCity(here.getX(), here.getZ());
            level.getServer().execute(() -> {
                if (city == null) {
                    listener.accept(Component.translatable("dialog.nukemod.settler.3"));
                    return;
                }
                int dx = city.x() - here.getX(), dz = city.z() - here.getZ();
                String[] names = {"south", "southwest", "west", "northwest", "north", "northeast", "east", "southeast"};
                String direction = names[Math.floorMod(Math.round((float) (Math.atan2(-dx, dz) / (Math.PI / 4))), 8)];
                int distance = (int) Math.round(Math.hypot(dx, dz) / 50) * 50;
                listener.accept(Component.translatable("dialog.nukemod.directions", city.name(), distance,
                        Component.translatable("direction.nukemod." + direction)));
            });
        });
    }

    private void say(Player player, Component line) {
        player.displayClientMessage(Component.translatable("chat.type.text", getDisplayName(), line), false);
    }

    @Override
    protected Component getTypeName() {
        return Component.translatable("entity.nukemod.survivor." + getRole().key());
    }

    @Override
    protected void updateTrades() {
        if (getRole().trades()) SurvivorTrades.fill(getOffers(), getRole(), random);
    }

    @Override
    protected void rewardTradeXp(MerchantOffer offer) {
    }

    @Override
    public boolean showProgressBar() {
        return false;
    }

    // ---------------------------------------------------------------- the rest

    // Eggs give a random one, who stays around here
    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        if (!hasRole) settle(Role.values()[random.nextInt(Role.values().length)], blockPosition(), 8);
        return super.finalizeSpawn(level, difficulty, reason, data, tag);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Role", getRole().name());
        tag.putInt("Variant", getVariant());
        tag.putLong("RestockAt", restockAt);
        if (hasRestriction()) {
            tag.put("Home", NbtUtils.writeBlockPos(getRestrictCenter()));
            tag.putFloat("HomeRadius", getRestrictRadius());
        }
        if (offender != null) {
            tag.putUUID("Offender", offender);
            tag.putLong("GrudgeUntil", grudgeUntil);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Role")) {
            for (Role role : Role.values()) if (role.name().equals(tag.getString("Role"))) setRole(role);
        }
        entityData.set(VARIANT, tag.getInt("Variant"));
        restockAt = tag.getLong("RestockAt");
        if (tag.contains("Home")) restrictTo(NbtUtils.readBlockPos(tag.getCompound("Home")), Math.round(tag.getFloat("HomeRadius")));
        if (tag.hasUUID("Offender")) {
            offender = tag.getUUID("Offender");
            grudgeUntil = tag.getLong("GrudgeUntil");
        }
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return null;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return null; // a whole town of them would be a lot of noise
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VILLAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VILLAGER_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.75f;
    }
}
