package net.cozy.nukemod.labs;

import net.cozy.nukemod.materials.WastelandMaterials;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** The revolver of the man who ended the world. Everyone it kills leaves something of value. */
public class GoldenRevolver extends GunItem {

    // --- Tune these to taste ---
    private static final int COOLDOWN = 12; // ticks between shots
    private static final double RANGE = 48;
    private static final float DAMAGE = 18;
    private static final int LEAST_PROFIT = 1, MOST_PROFIT = 3; // scrap metal for each kill

    GoldenRevolver() {
        super(LabItems.ENERGY_CELL, COOLDOWN);
    }

    @Override
    void fire(ServerLevel level, Player player) {
        level.playSound(null, player.blockPosition(), SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.PLAYERS, 1, 1.5f);
        Vec3 end = reach(level, player, RANGE);
        EntityHitResult hit = aim(level, player, end);
        ArcRifle.draw(level, muzzle(player), hit == null ? end : hit.getEntity().getBoundingBox().getCenter(), Nation.CRANEWELL.dust(0.7f), 0);
        if (hit == null) return;
        LivingEntity target = (LivingEntity) hit.getEntity();
        boolean alive = target.isAlive();
        target.hurt(level.damageSources().playerAttack(player), DAMAGE);
        if (alive && target.isDeadOrDying()) {
            target.spawnAtLocation(WastelandMaterials.SCRAP_METAL.get().getDefaultInstance().copyWithCount(Mth.nextInt(level.random, LEAST_PROFIT, MOST_PROFIT)));
        }
    }
}
