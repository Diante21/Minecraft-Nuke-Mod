package net.cozy.nukemod.creatures;

import net.cozy.nukemod.radiation.Radiation;
import net.cozy.nukemod.textures.NukeModParticles;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.level.Level;

/** Runs at you with a small nuke. Kill it before it gets close, or shoot it among its friends: arrows set the bomb off. */
public class MutantBomberEntity extends SuperMutantEntity {

    // --- Tune these to taste ---
    private static final float BLAST = 3.5f;       // a creeper's is 3
    private static final float RADS = 80;          // in the middle
    private static final double RADS_RANGE = 12;
    private static final int FUSE = 24;            // ticks
    private static final double LIGHTS_AT = 3.5;   // blocks from its target
    private static final double GIVES_UP_AT = 8;

    private int fuse = -1; // counts down once lit

    public MutantBomberEntity(EntityType<? extends MutantBomberEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return SuperMutantEntity.createAttributes()
                .add(Attributes.MAX_HEALTH, 30)
                .add(Attributes.MOVEMENT_SPEED, 0.27);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(4, new MeleeAttackGoal(this, 1.35, true) {
            @Override
            protected void checkAndPerformAttack(LivingEntity target, double distance) {
                // The bomb does that
            }
        });
    }

    @Override
    protected boolean isArmed() {
        return false;
    }

    @Override
    protected void equip(RandomSource random) {
        // Its hands are full
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity target = getTarget();
        if (target == null) {
            fuse = -1;
            return;
        }
        double distance = distanceTo(target);
        if (fuse < 0) {
            if (distance < LIGHTS_AT && getSensing().hasLineOfSight(target)) fuse = FUSE;
            else if (tickCount % 12 == 0) beep(1);
        } else if (distance > GIVES_UP_AT) {
            fuse = -1;
        } else {
            if (fuse % 3 == 0) beep(1.6f);
            if (fuse-- == 0) detonate();
        }
    }

    private void beep(float pitch) {
        playSound(SoundEvents.NOTE_BLOCK_BIT.get(), 1.5f, pitch);
        ((ServerLevel) level()).sendParticles(ParticleTypes.SMALL_FLAME, getX(), getY(1.1), getZ(), 2, 0.2, 0.1, 0.2, 0.01);
    }

    private void detonate() {
        dead = true;
        blast();
        discard();
    }

    private void blast() {
        ServerLevel level = (ServerLevel) level();
        level.explode(this, getX(), getY(0.5), getZ(), BLAST, Level.ExplosionInteraction.MOB);
        level.sendParticles(NukeModParticles.RADIATION.get(), getX(), getY(0.5), getZ(), 80, 3, 1.5, 3, 0.05);
        for (ServerPlayer player : level.players()) {
            double distance = distanceTo(player);
            if (distance < RADS_RANGE && player.isAlive()) Radiation.exposeOutside(player, (float) (RADS * (1 - distance / RADS_RANGE)));
        }
    }

    @Override
    public void die(DamageSource source) {
        boolean died = dead;
        super.die(source);
        if (!died && dead && !level().isClientSide && source.is(DamageTypeTags.IS_PROJECTILE)) blast();
    }
}
