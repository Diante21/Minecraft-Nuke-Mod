package net.cozy.nukemod.util;

import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/**
 * Small helper for applying "radiation"-style effects.
 *
 * Keep gameplay logic out of individual blocks/items so you can reuse it.
 */
public final class RadiationHelper {

    private static double rad_sickness_meter = 0.0; // This is a placeholder for a more complex radiation sickness system.
    // For now, it's just a simple meter that increases with exposure and decreases over time.

    private RadiationHelper() {
    }

    /**
     * Applies a simple set of radiation sickness effects.
     *
     * Contract:
     * - Server-side only (caller should guard with !level.isClientSide()).
     * - Safe to call often; internally throttled by world time + (pos hash).
     */
    public static void irradiateFromBlock(Level level, BlockPos sourcePos, Entity target,
                                          int intervalTicks,
                                          int radiusBlocks,
                                          int nauseaSeconds,
                                          int weaknessSeconds,
                                          int hungerSeconds) {
        if (!(target instanceof LivingEntity living)) {
            return;
        }

        // Don’t spam effects every tick. This gives consistent pulses per-block position.
        long time = level.getGameTime();
        long salt = sourcePos.asLong();
        if (((time + salt) % intervalTicks) != 0) {
            return;
        }

        // Only affect entities within radius.
        double maxDistSq = (double) radiusBlocks * (double) radiusBlocks;
        if (target.distanceToSqr(sourcePos.getX() + 0.5, sourcePos.getY() + 0.5, sourcePos.getZ() + 0.5) > maxDistSq) {
            return;
        }

        // Radiation sickness: mild but noticeable.
        if (nauseaSeconds > 0) {
            living.addEffect(new MobEffectInstance(MobEffects.CONFUSION, nauseaSeconds * 20, 0, true, false, true));
        }
        if (weaknessSeconds > 0) {
            living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, weaknessSeconds * 20, 0, true, false, true));
        }
        if (hungerSeconds > 0) {
            living.addEffect(new MobEffectInstance(MobEffects.HUNGER, hungerSeconds * 20, 0, true, false, true));
        }
    }





}

