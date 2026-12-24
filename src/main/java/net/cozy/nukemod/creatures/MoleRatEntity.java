package net.cozy.nukemod.creatures;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.EnumSet;

/** A bald digger the size of a dog. Out of reach, it dives into soft ground and comes up beside its prey. */
public class MoleRatEntity extends Monster {

    // --- Tune these to taste ---
    private static final int PACK_MIN = 2; // besides the first
    private static final int PACK_MAX = 4;
    private static final int DIG_COOLDOWN = 120; // ticks
    private static final double DIG_FROM = 5;    // blocks from its prey
    private static final double DIG_UP_TO = 20;

    /** Ticks it takes to disappear, and to come out again. */
    private static final int DIG_TICKS = 12;

    private static final EntityDataAccessor<Boolean> DIGGING = SynchedEntityData.defineId(MoleRatEntity.class, EntityDataSerializers.BOOLEAN);

    private int digCooldown;
    private float depth, lastDepth; // 0 above ground, 1 below

    public MoleRatEntity(EntityType<? extends MoleRatEntity> type, Level level) {
        super(type, level);
        xpReward = 4;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 14)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 3)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DIGGING, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new DigGoal());
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public boolean isDigging() {
        return entityData.get(DIGGING);
    }

    /** How far it is into the ground, from 0 to 1. */
    public float getDepth(float partialTick) {
        return Mth.lerp(partialTick, lastDepth, depth);
    }

    @Override
    public void tick() {
        super.tick();
        if (digCooldown > 0) digCooldown--;
        lastDepth = depth;
        depth = Mth.clamp(depth + (isDigging() ? 1f : -1f) / DIG_TICKS, 0, 1);
        if (level() instanceof ServerLevel level && depth > 0 && tickCount % 2 == 0) {
            BlockState ground = getBlockStateOn();
            if (ground.isAir()) return;
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), getX(), getY() + 0.1, getZ(), 8, 0.3, 0.1, 0.3, 0.05);
            playSound(ground.getSoundType().getBreakSound(), 0.4f, 0.8f);
        }
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source) || isDigging() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    private boolean isSoft(BlockPos pos) {
        BlockState state = level().getBlockState(pos);
        return state.isFaceSturdy(level(), pos, net.minecraft.core.Direction.UP) && (state.is(BlockTags.MINEABLE_WITH_SHOVEL)
                || state.is(BlockTags.BASE_STONE_OVERWORLD));
    }

    // Somewhere to come up, close to the target but not under its feet
    @Nullable
    private BlockPos findExit(LivingEntity target) {
        for (int attempt = 0; attempt < 24; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2, distance = 1.8 + random.nextDouble() * 1.7;
            BlockPos around = BlockPos.containing(target.getX() + Math.cos(angle) * distance, target.getY(), target.getZ() + Math.sin(angle) * distance);
            for (int offset : new int[]{0, 1, -1, 2, -2}) {
                BlockPos pos = around.above(offset);
                if (isSoft(pos.below()) && level().getFluidState(pos).isEmpty()
                        && level().noCollision(getType().getAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5))) return pos;
            }
        }
        return null;
    }

    private class DigGoal extends Goal {

        private int ticks;

        DigGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            if (target == null || !target.isAlive() || digCooldown > 0 || !onGround() || !isSoft(getOnPos())) return false;
            double distance = distanceTo(target);
            return distance > DIG_FROM && distance < DIG_UP_TO;
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < DIG_TICKS * 2;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            getNavigation().stop();
            entityData.set(DIGGING, true);
        }

        @Override
        public void tick() {
            if (++ticks != DIG_TICKS + 2) return;
            LivingEntity target = getTarget();
            BlockPos exit = target == null ? null : findExit(target);
            if (exit != null) {
                teleportTo(exit.getX() + 0.5, exit.getY(), exit.getZ() + 0.5);
                getLookControl().setLookAt(target);
            }
            entityData.set(DIGGING, false);
        }

        @Override
        public void stop() {
            entityData.set(DIGGING, false);
            digCooldown = DIG_COOLDOWN;
        }
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData group, @Nullable CompoundTag tag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, group, tag);
        if (Packs.isLeader(reason, group)) {
            Packs.spawnAround(this, CreatureTypes.MOLE_RAT.get(), Mth.nextInt(random, PACK_MIN, PACK_MAX), level, difficulty);
        }
        return result;
    }

    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return 0; // light doesn't bother it
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.RABBIT_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.RABBIT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.RABBIT_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.45f + random.nextFloat() * 0.15f;
    }
}
