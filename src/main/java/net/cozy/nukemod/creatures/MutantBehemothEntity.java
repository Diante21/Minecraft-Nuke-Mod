package net.cozy.nukemod.creatures;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** A mutant that never stopped growing. Slow and very rare. Its slam throws everyone near it into the air. */
public class MutantBehemothEntity extends SuperMutantEntity {

    // --- Tune these to taste ---
    private static final int SLAM_COOLDOWN = 100; // ticks
    private static final int SLAM_WINDUP = 14;
    private static final double SLAM_FROM = 5.5;   // blocks from its target
    private static final double SLAM_RADIUS = 8;
    private static final float SLAM_DAMAGE = 10;

    private int slamCooldown = SLAM_COOLDOWN;
    private int windup = -1;

    public MutantBehemothEntity(EntityType<? extends MutantBehemothEntity> type, Level level) {
        super(type, level);
        xpReward = 80;
        setMaxUpStep(1.5f);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return SuperMutantEntity.createAttributes()
                .add(Attributes.MAX_HEALTH, 220)
                .add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.ATTACK_DAMAGE, 18)
                .add(Attributes.ATTACK_KNOCKBACK, 1.8)
                .add(Attributes.ARMOR, 8)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.FOLLOW_RANGE, 40);
    }

    @Override
    protected void equip(RandomSource random) {
        // Its hydrant is part of the model
    }

    @Override
    protected void bringSquad(ServerLevelAccessor level, DifficultyInstance difficulty) {
        // Even other mutants keep away
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (slamCooldown > 0) slamCooldown--;
        if (windup > 0) {
            getNavigation().stop();
            windup--;
        } else if (windup == 0) {
            windup = -1;
            slam((ServerLevel) level());
        } else if (slamCooldown == 0 && onGround() && getTarget() != null && distanceTo(getTarget()) < SLAM_FROM) {
            slamCooldown = SLAM_COOLDOWN;
            windup = SLAM_WINDUP;
            playSound(SoundEvents.RAVAGER_ROAR, 2, 0.5f);
            swing(InteractionHand.MAIN_HAND);
        }
    }

    // Not while it is winding up
    @Override
    public boolean doHurtTarget(Entity target) {
        return windup < 0 && super.doHurtTarget(target);
    }

    private void slam(ServerLevel level) {
        playSound(SoundEvents.GENERIC_EXPLODE, 1.5f, 0.6f);
        BlockState ground = getBlockStateOn();
        if (!ground.isAir()) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), getX(), getY() + 0.2, getZ(), 250, SLAM_RADIUS / 2, 0.2, SLAM_RADIUS / 2, 0.3);
        }
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SLAM_RADIUS, 1, SLAM_RADIUS))) {
            double distance = distanceTo(victim);
            if (victim instanceof SuperMutantEntity || distance > SLAM_RADIUS || !victim.onGround()) continue; // jump to avoid it
            if (!EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(victim)) continue;
            victim.hurt(damageSources().mobAttack(this), SLAM_DAMAGE);
            Vec3 away = victim.position().subtract(position()).multiply(1, 0, 1).normalize().scale(0.6);
            victim.setDeltaMovement(away.x, 0.8, away.z);
            victim.hurtMarked = true;
        }
    }

    @Override
    public float getVoicePitch() {
        return 0.3f + random.nextFloat() * 0.1f;
    }
}
