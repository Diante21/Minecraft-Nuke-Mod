package net.cozy.nukemod.reactor;

import net.cozy.nukemod.block.UraniumBlocks;
import net.cozy.nukemod.materials.WastelandMaterials;
import net.cozy.nukemod.radiation.Radiation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** A nuclear explosion: a round hole lined with trinitite, a normal explosion's damage, and a burst of radiation. */
public final class NuclearBlast {

    private static final float BLASTPROOF = 1000;   // obsidian and tougher blocks survive
    private static final float RADS = 400;          // in the middle
    private static final float RADS_RANGE = 4;      // as a multiple of the radius

    private NuclearBlast() {
    }

    public static void detonate(ServerLevel level, BlockPos center, int radius) {
        // A creeper-style explosion would go around walls, so clear the hole first
        carve(level, center, radius);
        Vec3 middle = Vec3.atCenterOf(center);
        level.explode(null, middle.x, middle.y, middle.z, radius, Level.ExplosionInteraction.NONE);

        double range = radius * RADS_RANGE;
        for (ServerPlayer player : level.players()) {
            double distance = Math.sqrt(player.distanceToSqr(middle));
            if (distance < range && player.isAlive()) {
                Radiation.exposeOutside(player, (float) (RADS * (1 - distance / range)));
            }
        }
        showCloud(level, middle, radius);
    }

    private static void carve(ServerLevel level, BlockPos center, int radius) {
        RandomSource random = level.random;
        int reach = radius + 2;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-reach, -reach, -reach), center.offset(reach, reach, reach))) {
            if (level.isOutsideBuildHeight(pos)) continue;
            double distance = Math.sqrt(pos.distSqr(center)) + random.nextDouble() * 0.8;
            if (distance >= reach) continue;

            BlockState state = level.getBlockState(pos);
            if (state.isAir() || state.getExplosionResistance(level, pos, null) >= BLASTPROOF) continue;
            if (distance < radius) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            } else if (pos.getY() < center.getY() && !state.hasBlockEntity() && state.isSolidRender(level, pos)) {
                level.setBlock(pos, melted(random, state), Block.UPDATE_ALL);
            }
        }
    }

    // The ground around the bottom half
    private static BlockState melted(RandomSource random, BlockState original) {
        float roll = random.nextFloat();
        if (roll < 0.35f) return WastelandMaterials.TRINITITE.get().defaultBlockState();
        if (roll < 0.38f) return UraniumBlocks.RADIOACTIVE_URANIUM_ORE.get().defaultBlockState();
        if (roll < 0.42f) return Blocks.MAGMA_BLOCK.defaultBlockState();
        if (roll < 0.75f) return Blocks.BLACKSTONE.defaultBlockState();
        return original;
    }

    // A mushroom cloud: a stem with a wide cap
    private static void showCloud(ServerLevel level, Vec3 middle, int radius) {
        level.playSound(null, middle.x, middle.y, middle.z, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 12, 0.4f);
        for (ServerPlayer player : level.players()) {
            show(level, player, ParticleTypes.EXPLOSION_EMITTER, middle, 12, radius * 0.5);
            for (int height = 0; height < radius * 2; height += 2) {
                show(level, player, ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, middle.add(0, height, 0), 20, 1);
            }
            Vec3 cap = middle.add(0, radius * 2, 0);
            show(level, player, ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, cap, 200, radius * 0.5);
            show(level, player, ParticleTypes.EXPLOSION_EMITTER, cap, 6, radius * 0.4);
        }
    }

    private static void show(ServerLevel level, ServerPlayer player, ParticleOptions particle, Vec3 at, int count, double spread) {
        level.sendParticles(player, particle, true, at.x, at.y, at.z, count, spread, spread * 0.4, spread, 0.02);
    }
}
