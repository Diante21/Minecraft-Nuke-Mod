package net.cozy.nukemod.wasteland.regions;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.block.UraniumBlocks;
import net.cozy.nukemod.materials.WastelandMaterials;
import net.cozy.nukemod.wasteland.ruins.HighwayNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Runs once per chunk before anything is built, and turns the ground into that of the region. */
public class RegionGroundFeature extends Feature<NoneFeatureConfiguration> {

    public RegionGroundFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        ChunkPos chunk = new ChunkPos(context.origin());
        GroundZero crater = GroundZero.near(level.getLevel(), chunk.getMiddleBlockX(), chunk.getMiddleBlockZ());
        boolean pools = !hasBuildings(level.getChunk(chunk.x, chunk.z)) && !isNearRoad(level, chunk);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) {
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                int top = top(level, x, z);
                if (crater != null && carve(level, crater, x, z, top, random)) continue;
                BlockState ground = level.getBlockState(pos.set(x, top, z));
                if (!ground.getFluidState().isEmpty() || ground.isAir()) continue;
                Region region = Region.of(level.getBiome(pos));
                if (region == null) continue;
                switch (region) {
                    case GLASSED_DESERT -> glass(level, pos, crater, random);
                    case TOXIC_SWAMP -> swamp(level, pos, pools, random);
                    case BURNED_FOREST -> burn(level, pos, random);
                }
            }
        }
        if (crater != null && crater.x() >> 4 == chunk.x && crater.z() >> 4 == chunk.z) bomb(level, crater, random);
        return true;
    }

    // ---------------------------------------------------------------- glassed desert

    // What is left of it. The lead case kept its contents.
    private static void bomb(WorldGenLevel level, GroundZero crater, RandomSource random) {
        int x = (crater.x() & ~15) + 8, z = (crater.z() & ~15) + 8; // where all of it fits in this chunk
        int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x + dx, y - 1, z + dz);
                set(level, pos, WastelandMaterials.TRINITITE.get());
                boolean edge = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
                for (int i = 0; i <= 5; i++) {
                    pos.set(x + dx, y + i, z + dz);
                    float roll = random.nextFloat();
                    set(level, pos, !edge || corner || i > 3 && !(roll < 0.2f) || i > 0 && roll < 0.3f || dz == -2 && dx == 0 && i < 3 ? Blocks.AIR
                            : roll < 0.8f ? WastelandMaterials.LEAD_BLOCK.get() : WastelandMaterials.SCRAP_HEAP.get());
                }
            }
        }
        BlockPos chest = new BlockPos(x, y, z + 1);
        set(level, chest, Blocks.CHEST);
        RandomizableContainerBlockEntity.setLootTable(level, random, chest, new ResourceLocation(NukeMod.MOD_ID, "chests/ground_zero"));
    }

    private static void glass(WorldGenLevel level, BlockPos.MutableBlockPos pos, GroundZero crater, RandomSource random) {
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        // The closer to the bomb, the more glass
        double heat = crater == null ? 0 : Math.max(0, 1 - (Math.hypot(x - crater.x(), z - crater.z()) - crater.radius()) / 110);
        double vein = Math.abs(noise(x, z, 0.03));
        float roll = random.nextFloat();
        Block block;
        if (vein < 0.02 + heat * 0.08 && roll < 0.75f) block = WastelandMaterials.TRINITITE.get();
        else if (vein < 0.3 + heat * 0.7) block = roll < 0.92f ? RegionBlocks.GLASSED_SAND.get() : Blocks.SMOOTH_SANDSTONE;
        else block = roll < 0.45f ? RegionBlocks.GLASSED_SAND.get() : Blocks.SAND;
        for (int i = 1; i <= 3; i++) {
            if (level.getBlockState(pos.set(x, y - i, z)).isAir()) return; // a cave is no place for sand
            set(level, pos, Blocks.SANDSTONE);
        }
        set(level, pos.set(x, y, z), block);
    }

    // True if this column is part of the crater
    private static boolean carve(WorldGenLevel level, GroundZero crater, int x, int z, int top, RandomSource random) {
        double distance = Math.hypot(x - crater.x(), z - crater.z()) + noise(x, z, 0.08) * 2.5;
        double t = Math.max(0, distance / crater.radius());
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        if (t >= 1) {
            double rim = (distance - crater.radius()) / GroundZero.RIM;
            if (rim >= 1) return false;
            int height = (int) Math.round(4 * (1 - rim) * (0.8 + 0.4 * random.nextFloat()));
            for (int y = top + 1; y <= top + height; y++) set(level, pos.set(x, y, z), rubble(random));
            set(level, pos.set(x, top, z), rubble(random));
            return true;
        }
        int floor = Math.min(top, crater.ground() - (int) Math.round(crater.depth() * (1 - t * t) + noise(x, z, 0.12)));
        for (int y = floor + 1; y <= top; y++) set(level, pos.set(x, y, z), Blocks.AIR);
        float roll = random.nextFloat();
        Block block = t < 0.25 && roll < 0.02f ? UraniumBlocks.RADIOACTIVE_URANIUM_ORE.get()
                : roll < 1.1 - t * 0.9 ? WastelandMaterials.TRINITITE.get() : rubble(random);
        set(level, pos.set(x, floor, z), block);
        for (int y = floor - 1; y >= floor - 3; y--) {
            BlockState below = level.getBlockState(pos.set(x, y, z));
            if (below.isAir() || !below.getFluidState().isEmpty()) set(level, pos, Blocks.BLACKSTONE);
        }
        // Lakes under ground must not pour in through the walls
        for (int y = floor + 1; y <= top; y++) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                pos.set(x + side.getStepX(), y, z + side.getStepZ());
                if (!level.getFluidState(pos).isEmpty()) set(level, pos, Blocks.BLACKSTONE);
            }
        }
        return true;
    }

    private static Block rubble(RandomSource random) {
        float roll = random.nextFloat();
        return roll < 0.35f ? Blocks.BLACKSTONE : roll < 0.6f ? Blocks.BASALT : roll < 0.63f ? Blocks.MAGMA_BLOCK : RegionBlocks.GLASSED_SAND.get();
    }

    // ---------------------------------------------------------------- toxic swamp

    private static void swamp(WorldGenLevel level, BlockPos.MutableBlockPos pos, boolean pools, RandomSource random) {
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        double wet = noise(x, z, 0.045) + noise(x, z, 0.13) * 0.3;
        if (pools && wet > 0.22 && isEnclosed(level, x, y, z)) {
            int depth = wet > 0.5 ? 3 : wet > 0.35 ? 2 : 1;
            for (int i = 0; i < depth; i++) set(level, pos.set(x, y - i, z), Blocks.WATER);
            for (int i = depth; i < depth + 2; i++) set(level, pos.set(x, y - i, z), random.nextFloat() < 0.4f ? RegionBlocks.TOXIC_SLUDGE.get() : Blocks.MUD);
            // Nothing may drain into a cave next to the pool
            for (int i = 1; i < depth; i++) {
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    if (level.getBlockState(pos.set(x + side.getStepX(), y - i, z + side.getStepZ())).isAir()) set(level, pos, Blocks.MUD);
                }
            }
            return;
        }
        float roll = random.nextFloat();
        boolean shore = wet > 0.1;
        double dry = noise(x + 300, z, 0.06) + (roll - 0.5) * 0.25; // patches rather than single blocks
        Block block = shore && roll < 0.3f ? RegionBlocks.TOXIC_SLUDGE.get() : shore || dry < 0.25 ? Blocks.MUD
                : dry < 0.5 ? Blocks.PACKED_MUD : Blocks.COARSE_DIRT;
        set(level, pos, block);
    }

    // Water stays where it is if no side is lower
    private static boolean isEnclosed(WorldGenLevel level, int x, int y, int z) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (top(level, x + side.getStepX(), z + side.getStepZ()) < y) return false;
        }
        return true;
    }

    private static boolean hasBuildings(ChunkAccess chunk) {
        return chunk.getAllReferences().entrySet().stream().anyMatch(entry ->
                entry.getKey().step() == GenerationStep.Decoration.SURFACE_STRUCTURES && !entry.getValue().isEmpty());
    }

    private static boolean isNearRoad(WorldGenLevel level, ChunkPos chunk) {
        HighwayNetwork highways = HighwayNetwork.get(level.getLevel());
        return highways != null && highways.isNear(chunk.getMiddleBlockX(), chunk.getMiddleBlockZ(), 22);
    }

    // ---------------------------------------------------------------- burned forest

    private static void burn(WorldGenLevel level, BlockPos.MutableBlockPos pos, RandomSource random) {
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        double heat = noise(x, z, 0.07);
        float roll = random.nextFloat();
        double dry = noise(x + 300, z, 0.06) + (roll - 0.5) * 0.3;
        set(level, pos, heat > 0.55 && roll < 0.12f ? Blocks.MAGMA_BLOCK : dry < 0.4 ? RegionBlocks.CHARRED_SOIL.get() : dry < 0.75 ? Blocks.COARSE_DIRT : Blocks.GRAVEL);
        if (level.getBlockState(pos.set(x, y - 1, z)).isAir()) set(level, pos, Blocks.DIRT);
    }

    // ---------------------------------------------------------------- tools

    static int top(WorldGenLevel level, int x, int z) {
        return level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
    }

    /** From -1 to 1, in patches that are smaller the larger the scale. */
    @SuppressWarnings("deprecation")
    static double noise(int x, int z, double scale) {
        return Biome.BIOME_INFO_NOISE.getValue(x * scale, z * scale, false);
    }

    private static void set(WorldGenLevel level, BlockPos pos, Block block) {
        level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS);
    }
}
