package net.cozy.nukemod.wasteland.caves;

import net.cozy.nukemod.textures.NukeModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Grows on any side of a block. */
public class RadCrystalBlock extends AmethystClusterBlock {

    RadCrystalBlock(Properties properties) {
        super(10, 3, properties);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(15) != 0) return;
        level.addParticle(NukeModParticles.RADIATION.get(), pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble(),
                pos.getZ() + random.nextDouble(), 0, 0.02, 0);
    }
}
