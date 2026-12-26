package net.cozy.nukemod.creatures;

import net.cozy.nukemod.labs.ArcRifle;
import net.cozy.nukemod.labs.LabItems;
import net.cozy.nukemod.labs.Nation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Still guards the secret lab it was built for. It leaves people alone while they hold that country's
 * keycard, until they attack it. Those of the Cranewell company make no exceptions.
 */
public class SentryBotEntity extends Monster implements RangedAttackMob {

    // --- Tune these to taste ---
    private static final float SHOT_DAMAGE = 5;
    private static final float ACCURACY = 0.75f;
    private static final int SHOT_INTERVAL = 32; // ticks
    private static final float SHOT_RANGE = 15;

    private static final EntityDataAccessor<Integer> NATION = SynchedEntityData.defineId(SentryBotEntity.class, EntityDataSerializers.INT);

    public SentryBotEntity(EntityType<? extends SentryBotEntity> type, Level level) {
        super(type, level);
        xpReward = 12;
        setMaxUpStep(1);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 36)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.ARMOR, 8)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.FOLLOW_RANGE, 20);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(NATION, 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(3, new RangedAttackGoal(this, 1, SHOT_INTERVAL, SHOT_RANGE));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, SentryBotEntity.class).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, target -> !isStaff(target)));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, WastelandRaider.class, true));
    }

    private boolean isStaff(LivingEntity entity) {
        return getNation() != Nation.CRANEWELL && entity.isHolding(LabItems.keycardOf(getNation()));
    }

    public Nation getNation() {
        return Nation.values()[entityData.get(NATION)];
    }

    public void setNation(Nation nation) {
        entityData.set(NATION, nation.ordinal());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Nation", getNation().id());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        for (Nation nation : Nation.values()) {
            if (tag.getString("Nation").equals(nation.id())) setNation(nation);
        }
    }

    @Override
    protected Component getTypeName() {
        return Component.translatable("entity.nukemod.sentry_bot." + getNation().id());
    }

    // A beam that hits at once, though it doesn't always aim well
    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        if (!(level() instanceof ServerLevel level) || !hasLineOfSight(target)) return;
        Vec3 forward = Vec3.directionFromRotation(0, yBodyRot);
        Vec3 muzzle = position().add(forward.scale(0.9)).add(forward.cross(new Vec3(0, 1, 0)).scale(0.45)).add(0, 1, 0);
        Vec3 aim = target.getBoundingBox().getCenter();
        boolean hits = random.nextFloat() < ACCURACY;
        if (!hits) aim = aim.add(random.nextGaussian(), 0.6 + random.nextFloat() * 0.6, random.nextGaussian());
        ArcRifle.draw(level, muzzle, aim, getNation().dust(0.8f), 0);
        playSound(SoundEvents.FIREWORK_ROCKET_BLAST, 0.8f, 1.7f);
        if (hits) target.hurt(damageSources().mobAttack(this), SHOT_DAMAGE);
    }

    // ---------------------------------------------------------------- a machine

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return false;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.NOTE_BLOCK_BIT.value();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    @Override
    protected float getSoundVolume() {
        return 0.5f;
    }

    @Override
    public float getVoicePitch() {
        return 1.4f + random.nextFloat() * 0.3f;
    }
}
