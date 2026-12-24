package net.cozy.nukemod.creatures;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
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
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.UUID;

/** The worst thing in the deep: fast, armored, and with claws that go through most of what you wear. Rare, and alone. */
public class DreadclawEntity extends Monster {

    // --- Tune these to taste ---
    private static final float ENRAGED_BELOW = 0.4f; // share of its health
    private static final int ROAR_COOLDOWN = 400;    // ticks

    private static final AttributeModifier RAGE = new AttributeModifier(
            UUID.fromString("0c5e7d1a-94b2-4f3e-a6d8-71b2c3e4f590"), "Dreadclaw rage", 0.25, AttributeModifier.Operation.MULTIPLY_BASE);

    private int roarCooldown;
    private boolean rightStrike;

    public DreadclawEntity(EntityType<? extends DreadclawEntity> type, Level level) {
        super(type, level);
        xpReward = 60;
        setMaxUpStep(1);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 140)
                .add(Attributes.MOVEMENT_SPEED, 0.31)
                .add(Attributes.ATTACK_DAMAGE, 14)
                .add(Attributes.ATTACK_KNOCKBACK, 0.8)
                .add(Attributes.ARMOR, 10)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
                .add(Attributes.FOLLOW_RANGE, 28);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new LeapAtTargetGoal(this, 0.45f));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.25, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, SuperMutantEntity.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, WastelandRaider.class, true));
    }

    /** Which arm it is hitting with. It uses them in turn. */
    public boolean strikesWithRight() {
        return rightStrike;
    }

    @Override
    public void swing(InteractionHand hand, boolean updateSelf) {
        if (!swinging) rightStrike = !rightStrike;
        super.swing(hand, updateSelf);
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        boolean noticed = getTarget() == null && target != null;
        super.setTarget(target);
        if (noticed && roarCooldown == 0 && !level().isClientSide) {
            roarCooldown = ROAR_COOLDOWN;
            playSound(SoundEvents.RAVAGER_ROAR, 2.5f, 0.6f);
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (roarCooldown > 0) roarCooldown--;
        AttributeInstance speed = getAttribute(Attributes.MOVEMENT_SPEED);
        boolean enraged = getHealth() < getMaxHealth() * ENRAGED_BELOW;
        if (speed == null || speed.hasModifier(RAGE) == enraged) return;
        if (enraged) {
            speed.addTransientModifier(RAGE);
            playSound(SoundEvents.RAVAGER_ROAR, 2.5f, 0.8f);
        } else {
            speed.removeModifier(RAGE);
        }
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return super.causeFallDamage(distance - 8, multiplier, source);
    }

    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return 0; // light doesn't bother it
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.RAVAGER_STEP, 0.4f, 0.8f);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.RAVAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.RAVAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.RAVAGER_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.55f + random.nextFloat() * 0.15f;
    }
}
