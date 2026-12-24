package net.cozy.nukemod.wasteland.regions;

import net.cozy.nukemod.materials.WastelandMaterials;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.Set;

/** The small things lying around in a region: shards of glass, waste barrels, embers and ash. */
public class RegionDetailFeature extends Feature<NoneFeatureConfiguration> {

    public RegionDetailFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    // Only on wild ground, so nothing ends up on roads and floors
    private static boolean isWild(BlockState state) {
        return Set.of(RegionBlocks.GLASSED_SAND.get(), RegionBlocks.TOXIC_SLUDGE.get(), RegionBlocks.CHARRED_SOIL.get(),
                WastelandMaterials.TRINITITE.get(), Blocks.MUD, Blocks.SAND).contains(state.getBlock());
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        int minX = context.origin().getX() & ~15, minZ = context.origin().getZ() & ~15;

        for (int i = 0; i < 5; i++) {
            BlockPos pos = ground(level, minX + random.nextInt(16), minZ + random.nextInt(16));
            if (pos == null) continue;
            Region region = Region.of(level.getBiome(pos));
            if (region == Region.GLASSED_DESERT && i < 2) shard(level, pos, random);
            if (region == Region.TOXIC_SWAMP && i == 0 && random.nextInt(3) == 0) barrels(level, pos, random);
            if (region == Region.BURNED_FOREST && random.nextInt(3) == 0) fallenLog(level, pos, random);
        }
        for (int x = minX; x < minX + 16; x++) {
            for (int z = minZ; z < minZ + 16; z++) {
                if (RegionGroundFeature.noise(x, z, 0.09) + random.nextFloat() * 0.5 < 0.35) continue;
                BlockPos pos = ground(level, x, z);
                if (pos != null && Region.of(level.getBiome(pos)) == Region.BURNED_FOREST) set(level, pos, WastelandMaterials.ASH.get().defaultBlockState());
            }
        }
        return true;
    }

    // Free space on top of wild ground, or null
    private static BlockPos ground(WorldGenLevel level, int x, int z) {
        BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z), z);
        return level.getBlockState(pos).isAir() && isWild(level.getBlockState(pos.below())) ? pos : null;
    }

    // Ground that was thrown up and turned to glass before it came down
    private static void shard(WorldGenLevel level, BlockPos pos, RandomSource random) {
        int height = random.nextInt(4) == 0 ? 4 + random.nextInt(4) : 1 + random.nextInt(3);
        for (int y = 0; y < height; y++) {
            set(level, pos.above(y), (y < height / 2 ? WastelandMaterials.TRINITITE.get() : Blocks.GREEN_STAINED_GLASS).defaultBlockState());
        }
        if (height < 4) return;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos foot = pos.relative(side);
            int tall = random.nextInt(height / 2 + 1);
            if (!isWild(level.getBlockState(foot.below()))) continue;
            for (int y = 0; y < tall; y++) if (level.getBlockState(foot.above(y)).isAir()) set(level, foot.above(y), Blocks.GREEN_STAINED_GLASS.defaultBlockState());
        }
    }

    private static void barrels(WorldGenLevel level, BlockPos pos, RandomSource random) {
        for (int i = 0; i < 2 + random.nextInt(4); i++) {
            BlockPos at = ground(level, pos.getX() + random.nextInt(4), pos.getZ() + random.nextInt(4));
            if (at == null) continue;
            set(level, at, RegionBlocks.WASTE_BARREL.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.getRandom(random)));
            set(level, at.below(), RegionBlocks.TOXIC_SLUDGE.get().defaultBlockState());
        }
    }

    // Still glowing inside
    private static void fallenLog(WorldGenLevel level, BlockPos pos, RandomSource random) {
        Direction direction = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        for (int i = 0; i < 2 + random.nextInt(4); i++) {
            BlockPos at = pos.relative(direction, i);
            if (!level.getBlockState(at).canBeReplaced() || !isWild(level.getBlockState(at.below()))) return;
            Block log = random.nextFloat() < 0.4f ? RegionBlocks.SMOLDERING_LOG.get() : RegionBlocks.CHARRED_LOG.get();
            set(level, at, log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, direction.getAxis()));
        }
    }

    private static void set(WorldGenLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, Block.UPDATE_CLIENTS);
    }
}
