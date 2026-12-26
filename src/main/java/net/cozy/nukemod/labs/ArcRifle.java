package net.cozy.nukemod.labs;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/** Aurelia's prototype: a bolt that hits at once and jumps on to other monsters nearby. */
public class ArcRifle extends GunItem {

    // --- Tune these to taste ---
    private static final int COOLDOWN = 14;   // ticks between shots
    private static final double RANGE = 40;
    private static final float DAMAGE = 11;
    private static final int JUMPS = 3;       // how many more monsters it can reach
    private static final double JUMP_RANGE = 6;
    private static final float JUMP_DAMAGE = 0.7f; // of the damage before the jump

    ArcRifle() {
        super(LabItems.ENERGY_CELL, COOLDOWN);
    }

    @Override
    void fire(ServerLevel level, Player player) {
        Vec3 end = reach(level, player, RANGE), muzzle = muzzle(player);
        EntityHitResult hit = aim(level, player, end);
        level.playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.5f, 1.9f);
        level.playSound(null, player.blockPosition(), SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.PLAYERS, 0.7f, 1.6f);
        if (hit == null) {
            draw(level, muzzle, end, ParticleTypes.ELECTRIC_SPARK, 0.15);
            return;
        }

        LivingEntity target = (LivingEntity) hit.getEntity();
        Set<LivingEntity> reached = new HashSet<>();
        Vec3 from = muzzle;
        float damage = DAMAGE;
        for (int jump = 0; jump <= JUMPS; jump++) {
            Vec3 at = target.getBoundingBox().getCenter();
            draw(level, from, at, ParticleTypes.ELECTRIC_SPARK, jump == 0 ? 0.15 : 0.35);
            reached.add(target);
            target.hurt(level.damageSources().playerAttack(player), damage);
            damage *= JUMP_DAMAGE;
            from = at;
            Optional<LivingEntity> next = findNext(level, target, reached);
            if (next.isEmpty()) return;
            target = next.get();
        }
    }

    private static Optional<LivingEntity> findNext(ServerLevel level, LivingEntity last, Set<LivingEntity> reached) {
        return level.getEntitiesOfClass(LivingEntity.class, last.getBoundingBox().inflate(JUMP_RANGE),
                        entity -> entity instanceof Enemy && entity.isAlive() && !reached.contains(entity) && last.hasLineOfSight(entity))
                .stream().min(Comparator.comparingDouble(last::distanceToSqr));
    }

    /** A line of particles that strays a little, up to the given distance. */
    public static void draw(ServerLevel level, Vec3 from, Vec3 to, ParticleOptions particle, double stray) {
        int steps = Math.max(2, (int) (from.distanceTo(to) * 4));
        for (int i = 0; i <= steps; i++) {
            Vec3 at = from.lerp(to, i / (double) steps);
            double loose = stray * Math.sin(Math.PI * i / steps);
            level.sendParticles(particle, at.x + (level.random.nextDouble() - 0.5) * loose, at.y + (level.random.nextDouble() - 0.5) * loose,
                    at.z + (level.random.nextDouble() - 0.5) * loose, 1, 0, 0, 0, 0);
        }
    }
}
