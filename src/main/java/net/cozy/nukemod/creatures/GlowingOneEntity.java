package net.cozy.nukemod.creatures;

import net.cozy.nukemod.nn.zombies.SmartZombieEntity;
import net.cozy.nukemod.textures.NukeModParticles;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/**
 * A ghoul so irradiated that it glows. It gives off radiation, and every few seconds sends out a
 * pulse that heals the ghouls around it. Sometimes travels with a ghoul pack.
 */
public class GlowingOneEntity extends SmartZombieEntity {

    // --- Tune these to taste ---
    private static final int PULSE_INTERVAL = 200; // ticks
    private static final double PULSE_RANGE = 12;
    private static final float PULSE_HEAL = 8;

    public GlowingOneEntity(EntityType<? extends GlowingOneEntity> type, Level level) {
        super(type, level);
        xpReward = 20;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return SmartZombieEntity.createAttributes()
                .add(Attributes.MAX_HEALTH, 40)
                .add(Attributes.ATTACK_DAMAGE, 5);
    }

    @Override
    protected net.minecraft.resources.ResourceLocation getDefaultLootTable() {
        return getType().getDefaultLootTable();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide && random.nextFloat() < 0.35f) {
            level().addParticle(NukeModParticles.RADIATION.get(), getRandomX(0.6), getRandomY(), getRandomZ(0.6), 0, 0.03, 0);
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount % PULSE_INTERVAL == 0 && level() instanceof ServerLevel level) pulse(level);
    }

    // Heals every ghoul nearby, itself included
    private void pulse(ServerLevel level) {
        for (SmartZombieEntity ghoul : level.getEntitiesOfClass(SmartZombieEntity.class, getBoundingBox().inflate(PULSE_RANGE))) {
            ghoul.heal(PULSE_HEAL);
            ghoul.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0));
            level.sendParticles(NukeModParticles.RADIATION.get(), ghoul.getX(), ghoul.getY(1), ghoul.getZ(), 12, 0.4, 0.6, 0.4, 0.02);
        }
        level.sendParticles(NukeModParticles.RADIATION.get(), getX(), getY(0.5), getZ(), 60, 3, 1, 3, 0.05);
        level.playSound(null, blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 1.0f, 0.5f);
    }
}
