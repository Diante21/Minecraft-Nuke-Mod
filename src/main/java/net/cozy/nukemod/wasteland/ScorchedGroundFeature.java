package net.cozy.nukemod.wasteland;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.PinkPetalsBlock;
import net.minecraft.world.level.block.SmallDripleafBlock;
import net.minecraft.world.level.block.TallGrassBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Runs once per chunk after everything else. Turns grass into dry dirt and clears any greenery
 * that is left, such as the gardens in villages.
 */
public class ScorchedGroundFeature extends Feature<NoneFeatureConfiguration> {

    private static final int LOWEST_Y = 50; // below this there is no surface to scorch

    public ScorchedGroundFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int minX = context.origin().getX() & ~15;
        int minZ = context.origin().getZ() & ~15;

        for (int x = minX; x < minX + 16; x++) {
            for (int z = minZ; z < minZ + 16; z++) {
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
                top = Math.max(top, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z));
                for (int y = top; y >= LOWEST_Y; y--) {
                    BlockState state = level.getBlockState(pos.set(x, y, z));
                    if (state.isAir()) continue;

                    if (state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.PODZOL)) {
                        level.setBlock(pos, scorchedGround(x, z, context).defaultBlockState(), Block.UPDATE_CLIENTS);
                    } else if (isGreenery(state)) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
        return true;
    }

    // Patches of coarse dirt in plain dirt
    @SuppressWarnings("deprecation")
    private static Block scorchedGround(int x, int z, FeaturePlaceContext<?> context) {
        double patch = Biome.BIOME_INFO_NOISE.getValue(x * 0.06, z * 0.06, false);
        float coarseChance = patch > 0.2 ? 0.85f : 0.2f;
        return context.random().nextFloat() < coarseChance ? Blocks.COARSE_DIRT : Blocks.DIRT;
    }

    private static boolean isGreenery(BlockState state) {
        if (!state.getFluidState().isEmpty()) return false; // leave water plants alone

        Block block = state.getBlock();
        return block instanceof LeavesBlock && !state.getValue(LeavesBlock.PERSISTENT)
                || block instanceof TallGrassBlock
                || block instanceof FlowerBlock
                || block instanceof PinkPetalsBlock
                || block instanceof DoublePlantBlock && !(block instanceof SmallDripleafBlock);
    }
}
