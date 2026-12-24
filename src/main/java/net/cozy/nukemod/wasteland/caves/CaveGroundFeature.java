package net.cozy.nukemod.wasteland.caves;

import net.cozy.nukemod.wasteland.regions.RegionBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

import java.util.ArrayList;
import java.util.List;

/** Turns the walls, floors and ceilings of the caves in one chunk radioactive. Only natural stone changes. */
public class CaveGroundFeature extends Feature<NoneFeatureConfiguration> {

    // --- Tune these to taste ---
    // Noise goes from -1 to 1, so a higher number makes something rarer
    private static final double VEINS = -0.05, POOLS = 0.5, SLUDGE = 0.45, CRYSTALS = 0.4, THREADS = 0.2;
    private static final float CRYSTAL_CHANCE = 0.16f, THREAD_CHANCE = 0.16f;
    private static final int LONGEST_THREAD = 6;

    CaveGroundFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        List<BlockPos> stone = exposedStone(level, context.origin());
        if (stone.isEmpty()) return false;

        SimplexNoise noise = new SimplexNoise(RandomSource.create(level.getSeed() ^ 5501));
        stone.removeIf(pos -> noise(noise, pos, 200, 0.06) > POOLS && pool(level, pos));
        for (BlockPos pos : stone) {
            boolean floor = level.isEmptyBlock(pos.above());
            if (floor && noise(noise, pos, 400, 0.08) > SLUDGE) set(level, pos, RegionBlocks.TOXIC_SLUDGE.get().defaultBlockState());
            else if (noise(noise, pos, 0, 0.07) > VEINS) set(level, pos, irradiated(level.getBlockState(pos)));

            if (random.nextFloat() < CRYSTAL_CHANCE && noise(noise, pos, 600, 0.06) > CRYSTALS) {
                Direction side = Direction.getRandom(random);
                if (level.isEmptyBlock(pos.relative(side))) {
                    set(level, pos.relative(side), IrradiatedCaves.CRYSTAL.get().defaultBlockState().setValue(RadCrystalBlock.FACING, side));
                }
            } else if (random.nextFloat() < THREAD_CHANCE && noise(noise, pos, 800, 0.05) > THREADS) {
                threads(level, pos, Mth.nextInt(random, 1, LONGEST_THREAD));
            }
        }
        return true;
    }

    private static double noise(SimplexNoise noise, BlockPos pos, int offset, double scale) {
        return noise.getValue(pos.getX() * scale + offset, pos.getY() * scale, pos.getZ() * scale);
    }

    private static List<BlockPos> exposedStone(WorldGenLevel level, BlockPos origin) {
        List<BlockPos> found = new ArrayList<>();
        int minX = origin.getX() & ~15, minZ = origin.getZ() & ~15;
        for (int x = minX; x < minX + 16; x += 4) {
            for (int z = minZ; z < minZ + 16; z += 4) {
                int top = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
                for (int y = level.getMinBuildHeight(); y < top; y += 4) {
                    if (!IrradiatedCaves.is(level.getNoiseBiome(x >> 2, y >> 2, z >> 2))) continue;
                    for (BlockPos pos : BlockPos.betweenClosed(x, y, z, x + 3, y + 3, z + 3)) {
                        if (level.getBlockState(pos).is(BlockTags.BASE_STONE_OVERWORLD) && isExposed(level, pos)) found.add(pos.immutable());
                    }
                }
            }
        }
        return found;
    }

    private static boolean isExposed(WorldGenLevel level, BlockPos pos) {
        for (Direction side : Direction.values()) if (level.isEmptyBlock(pos.relative(side))) return true;
        return false;
    }

    // One deep, and only where the water can't run off
    private static boolean pool(WorldGenLevel level, BlockPos pos) {
        if (!level.isEmptyBlock(pos.above()) || !isFull(level, pos.below())) return false;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos next = pos.relative(side);
            if (!level.getBlockState(next).is(Blocks.WATER) && !isFull(level, next)) return false;
        }
        set(level, pos, Blocks.WATER.defaultBlockState());
        if (level.getBlockState(pos.below()).is(BlockTags.BASE_STONE_OVERWORLD)) set(level, pos.below(), RegionBlocks.TOXIC_SLUDGE.get().defaultBlockState());
        return true;
    }

    private static boolean isFull(WorldGenLevel level, BlockPos pos) {
        return level.getBlockState(pos).isCollisionShapeFullBlock(level, pos);
    }

    private static void threads(WorldGenLevel level, BlockPos ceiling, int length) {
        for (int i = 1; i <= length; i++) {
            BlockPos pos = ceiling.below(i);
            if (!level.isEmptyBlock(pos)) return;
            boolean tip = i == length || !level.isEmptyBlock(pos.below());
            set(level, pos, IrradiatedCaves.GLOW_THREADS.get().defaultBlockState().setValue(GlowThreadsBlock.TIP, tip));
        }
    }

    private static BlockState irradiated(BlockState stone) {
        Block block = stone.is(Blocks.DEEPSLATE) || stone.is(Blocks.TUFF) ? IrradiatedCaves.DEEPSLATE.get() : IrradiatedCaves.STONE.get();
        return block.defaultBlockState();
    }

    private static void set(WorldGenLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, Block.UPDATE_CLIENTS);
    }
}
