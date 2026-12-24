package net.cozy.nukemod.creatures;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.pathfinder.AmphibiousNodeEvaluator;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.phys.Vec3;

/**
 * Somebody's pet, flushed down long ago. Fast in water, where it drags its prey towards it, and
 * slower on land. Every cistern has an old one, far larger and tougher than the rest.
 */
public class SewerGatorEntity extends Monster {

    // --- Tune these to taste ---
    private static final double OLD_HEALTH = 130, OLD_DAMAGE = 13, OLD_ARMOR = 10;
    private static final float OLD_SIZE = 1.7f;
    private static final double DRAG = 0.5; // pull on prey in the water
    private static final int TURN = 40;      // degrees per tick. With less it circles around where it wants to go
    private static final double CHASE = 0.55, WANDER = 0.25;

    private static final EntityDataAccessor<Boolean> OLD = SynchedEntityData.defineId(SewerGatorEntity.class, EntityDataSerializers.BOOLEAN);

    public SewerGatorEntity(EntityType<? extends SewerGatorEntity> type, Level level) {
        super(type, level);
        xpReward = 14;
        setPathfindingMalus(BlockPathTypes.WATER, 0);
        setPathfindingMalus(BlockPathTypes.WATER_BORDER, 0);
        moveControl = new SwimControl(this);
        setMaxUpStep(1);
    }

    // The speed is what the swimming control expects. The goals only use a part of it.
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 45)
                .add(Attributes.MOVEMENT_SPEED, 1)
                .add(Attributes.ATTACK_DAMAGE, 8)
                .add(Attributes.ARMOR, 6)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
                .add(Attributes.FOLLOW_RANGE, 20);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(OLD, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(2, new MeleeAttackGoal(this, CHASE, true));
        goalSelector.addGoal(5, new RandomSwimmingGoal(this, WANDER, 30));
        goalSelector.addGoal(6, new RandomStrollGoal(this, WANDER, 160));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public boolean isOld() {
        return entityData.get(OLD);
    }

    /** Makes it one of the large ones. */
    public void setOld() {
        entityData.set(OLD, true);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(OLD_HEALTH);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(OLD_DAMAGE);
        getAttribute(Attributes.ARMOR).setBaseValue(OLD_ARMOR);
        setHealth(getMaxHealth());
        xpReward = 50;
    }

    /** How large it is compared to a normal one. */
    public float getSize() {
        return isOld() ? OLD_SIZE : 1;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return super.getDimensions(pose).scale(getSize());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> data) {
        super.onSyncedDataUpdated(data);
        if (OLD.equals(data)) refreshDimensions();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Old", isOld());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (!tag.getBoolean("Old")) return;
        float health = getHealth();
        setOld();
        if (tag.contains("Health")) setHealth(health);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (!super.doHurtTarget(target)) return false;
        playSound(SoundEvents.EVOKER_FANGS_ATTACK, 0.8f, 0.7f);
        if (target instanceof LivingEntity && target.isInWater()) {
            Vec3 pull = position().subtract(target.position()).normalize().scale(DRAG);
            target.setDeltaMovement(pull.x, Math.min(pull.y, -0.1), pull.z);
            target.hurtMarked = true;
        }
        return true;
    }

    // ---------------------------------------------------------------- swimming

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new AmphibiousPathNavigation(this, level) {
            @Override
            protected PathFinder createPathFinder(int maxVisitedNodes) {
                nodeEvaluator = new AnywhereEvaluator();
                nodeEvaluator.setCanPassDoors(true);
                return new PathFinder(nodeEvaluator, maxVisitedNodes);
            }
        };
    }

    /** Usually a mob swims up and down with its head, but this one keeps looking at its prey. */
    private static class SwimControl extends SmoothSwimmingMoveControl {
        SwimControl(Mob mob) {
            super(mob, 85, TURN, 0.1f, 0.45f, false);
        }

        @Override
        public void tick() {
            super.tick();
            if (!mob.isInWater() || !hasWanted() || mob.getNavigation().isDone()) return;
            Vec3 way = new Vec3(wantedX - mob.getX(), wantedY - mob.getY(), wantedZ - mob.getZ()).normalize();
            double speed = Math.hypot(mob.zza, mob.yya);
            mob.setZza((float) (way.horizontalDistance() * speed));
            mob.setYya((float) (way.y * speed));
        }
    }

    /** Usually land costs far more than water, and the search gives up before it reaches prey on land. */
    private static class AnywhereEvaluator extends AmphibiousNodeEvaluator {
        AnywhereEvaluator() {
            super(false);
        }

        @Override
        public void prepare(PathNavigationRegion region, Mob mob) {
            super.prepare(region, mob); // remembers the usual costs and restores them afterwards
            mob.setPathfindingMalus(BlockPathTypes.WALKABLE, 0);
            mob.setPathfindingMalus(BlockPathTypes.WATER_BORDER, 0);
        }
    }

    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance() && isInWater()) {
            moveRelative(getSpeed(), input);
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.9));
            if (horizontalCollision && moveControl.getWantedY() > getY()) { // out over the edge
                setDeltaMovement(getDeltaMovement().x, 0.3, getDeltaMovement().z);
            }
        } else {
            super.travel(input);
        }
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return 0; // light doesn't bother it
    }

    // ---------------------------------------------------------------- sounds

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.HOGLIN_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.HOGLIN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.HOGLIN_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return (isOld() ? 0.35f : 0.5f) + random.nextFloat() * 0.1f;
    }
}
