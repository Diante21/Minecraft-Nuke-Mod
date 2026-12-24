package net.cozy.nukemod.wasteland;

import net.cozy.nukemod.block.UraniumBlocks;
import net.cozy.nukemod.materials.WastelandMaterials;
import net.cozy.nukemod.wasteland.regions.GroundZero;
import net.cozy.nukemod.wasteland.ruins.HighwayNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** A blast crater. The heat turned the middle to green glass, which is still radioactive. */
public class CraterFeature extends Feature<NoneFeatureConfiguration> {

    private static final int MIN_RADIUS = 11;
    private static final int MAX_RADIUS = 18; // features can only reach into the neighboring chunks
    private static final int RIM = 3;
    private static final int MAX_SLOPE = 12;

    public CraterFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        int centerX = (context.origin().getX() & ~15) + 8;
        int centerZ = (context.origin().getZ() & ~15) + 8;
        int radius = MIN_RADIUS + random.nextInt(MAX_RADIUS - MIN_RADIUS + 1);
        if (!isClear(level, centerX, centerZ, radius)) return false;

        int ground = top(level, centerX, centerZ);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int reach = radius + RIM;
        for (int x = centerX - reach; x <= centerX + reach; x++) {
            for (int z = centerZ - reach; z <= centerZ + reach; z++) {
                double wobble = Biome.BIOME_INFO_NOISE.getValue(x * 0.15, z * 0.15, false) * 1.5;
                double distance = Math.hypot(x - centerX, z - centerZ) + wobble;
                int top = top(level, x, z);
                if (distance < radius) {
                    // The next chunk may already have plants growing here
                    if (level.getBlockState(pos.set(x, top + 1, z)).getBlock() instanceof BushBlock) set(level, pos, Blocks.AIR);
                    double t = Math.max(0, distance / radius);
                    int floor = Math.min(top, ground - (int) Math.round(radius * 0.45 * (1 - t * t)));
                    for (int y = floor + 1; y <= top; y++) set(level, pos.set(x, y, z), Blocks.AIR);
                    set(level, pos.set(x, floor, z), floorBlock(random, t));
                    for (int y = floor - 1; y >= floor - 2; y--) {
                        BlockState below = level.getBlockState(pos.set(x, y, z));
                        if (below.isAir() || !below.getFluidState().isEmpty()) set(level, pos, Blocks.STONE);
                    }
                } else if (distance < reach && random.nextFloat() < 0.7f) {
                    set(level, pos.set(x, top + 1, z), random.nextFloat() < 0.25f ? Blocks.BLACKSTONE : Blocks.COARSE_DIRT);
                }
            }
        }
        return true;
    }

    // t goes from 0 in the middle to 1 at the edge
    private static Block floorBlock(RandomSource random, double t) {
        float roll = random.nextFloat();
        if (t < 0.3 && roll < 0.03f) return UraniumBlocks.RADIOACTIVE_URANIUM_ORE.get();
        if (roll < 0.6 * (1 - t / 0.75)) return WastelandMaterials.TRINITITE.get();
        roll = random.nextFloat();
        return roll < 0.4f ? Blocks.BLACKSTONE : roll < 0.65f ? Blocks.BASALT : roll < 0.67f ? Blocks.MAGMA_BLOCK : Blocks.PACKED_MUD; // dead trees don't stand on these
    }

    // Dry, fairly flat land with no city, village or highway on it
    private static boolean isClear(WorldGenLevel level, int centerX, int centerZ, int radius) {
        int lowest = Integer.MAX_VALUE, highest = Integer.MIN_VALUE;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int x = centerX + dx * radius, z = centerZ + dz * radius;
                int top = top(level, x, z);
                if (top < level.getSeaLevel() - 1 || !level.getFluidState(pos.set(x, top, z)).isEmpty()) return false;
                lowest = Math.min(lowest, top);
                highest = Math.max(highest, top);

                boolean building = level.getChunk(pos).getAllReferences().entrySet().stream().anyMatch(entry ->
                        entry.getKey().step() == GenerationStep.Decoration.SURFACE_STRUCTURES && !entry.getValue().isEmpty());
                if (building) return false;
            }
        }
        if (highest - lowest > MAX_SLOPE) return false;
        if (GroundZero.isNear(level.getLevel().getChunkSource().randomState(), centerX, centerZ, radius + RIM)) return false;
        HighwayNetwork highways = HighwayNetwork.get(level.getLevel());
        return highways == null || !highways.isNear(centerX, centerZ, radius + RIM + 9);
    }

    private static int top(WorldGenLevel level, int x, int z) {
        return level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
    }

    private static void set(WorldGenLevel level, BlockPos pos, Block block) {
        level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS);
    }
}
