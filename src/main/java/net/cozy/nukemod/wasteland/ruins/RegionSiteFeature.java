package net.cozy.nukemod.wasteland.ruins;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.materials.WastelandMaterials;
import net.cozy.nukemod.wasteland.regions.GroundZero;
import net.cozy.nukemod.wasteland.regions.Region;
import net.cozy.nukemod.wasteland.regions.RegionBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * A small place with a chest that only one region has: a test bunker in the glassed desert, a waste dump
 * in the toxic swamp and a burned cabin in the forest.
 */
public class RegionSiteFeature extends Feature<NoneFeatureConfiguration> {

    private static final int SIZE = 13; // along each side
    private static final int MAX_SLOPE = 4;
    private static final int SPACING = 5; // in chunks. Tune this to taste

    public RegionSiteFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        ChunkPos chunk = new ChunkPos(context.origin());
        RandomSource random = context.random();
        if (!isPicked(level.getSeed(), chunk)) return false;
        int x0 = chunk.getMiddleBlockX() - SIZE / 2, z0 = chunk.getMiddleBlockZ() - SIZE / 2;
        int lowest = Integer.MAX_VALUE, highest = Integer.MIN_VALUE;
        BlockPos middle = null;
        for (int i = 0; i <= 2; i++) {
            for (int j = 0; j <= 2; j++) {
                int x = x0 + i * (SIZE - 1) / 2, z = z0 + j * (SIZE - 1) / 2;
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
                if (!level.getFluidState(new BlockPos(x, top, z)).isEmpty() && top < level.getSeaLevel()) return false;
                lowest = Math.min(lowest, top);
                highest = Math.max(highest, top);
                if (i == 1 && j == 1) middle = new BlockPos(x, top, z);
            }
        }
        Region region = Region.of(level.getBiome(middle));
        if (region == null || highest - lowest > MAX_SLOPE) return false;
        boolean building = level.getChunk(middle).getAllReferences().entrySet().stream().anyMatch(entry ->
                entry.getKey().step() == GenerationStep.Decoration.SURFACE_STRUCTURES && !entry.getValue().isEmpty());
        if (building) return false;
        HighwayNetwork highways = HighwayNetwork.get(level.getLevel());
        if (highways != null && highways.isNear(middle.getX(), middle.getZ(), SIZE + 8)) return false;
        if (GroundZero.isNear(level.getLevel().getChunkSource().randomState(), middle.getX(), middle.getZ(), SIZE)) return false;

        BoundingBox box = new BoundingBox(x0, middle.getY(), z0, x0 + SIZE - 1, middle.getY() + 12, z0 + SIZE - 1);
        Site site = new Site(level, box, random.nextLong(), Rotation.getRandom(random));
        site.prepareGround(box);
        site.build(region);
        return true;
    }

    // One chunk in every square of chunks, never right at two of its sides, so that no two sites touch
    private static boolean isPicked(long seed, ChunkPos chunk) {
        int cellX = Math.floorDiv(chunk.x, SPACING), cellZ = Math.floorDiv(chunk.z, SPACING);
        RandomSource random = RandomSource.create(Mth.getSeed(cellX, 77, cellZ) ^ seed);
        random.nextLong();
        return chunk.x == cellX * SPACING + random.nextInt(SPACING - 1) && chunk.z == cellZ * SPACING + random.nextInt(SPACING - 1);
    }

    private static class Site extends StructureCanvas {
        private final BoundingBox box;
        private final Rotation turn;

        Site(WorldGenLevel level, BoundingBox box, long seed, Rotation rotation) {
            // Reaches below the ground too
            super(level, new BoundingBox(box.minX(), box.minY() - 8, box.minZ(), box.maxX(), box.maxY() + 8, box.maxZ()), seed, rotation);
            this.box = box;
            this.turn = rotation;
        }

        @Override
        BlockPos world(int x, int y, int z) {
            return LandmarkBuilder.rotate(x, z, SIZE, turn).offset(box.minX(), box.minY() + y, box.minZ());
        }

        void build(Region region) {
            switch (region) {
                case GLASSED_DESERT -> bunker();
                case TOXIC_SWAMP -> dump();
                case BURNED_FOREST -> cabin();
            }
        }

        private void loot(int x, int y, int z, Direction facing, String name) {
            chest(x, y, z, facing, new ResourceLocation(NukeMod.MOD_ID, "chests/" + name));
        }

        private void floor(Block common, Block rare) {
            for (int x = 0; x < SIZE; x++) {
                for (int z = 0; z < SIZE; z++) put(x, 0, z, hash(x, 0, z) < 0.75f ? common : rare);
            }
        }

        // Where they watched the test from, much too close. Dummies stand outside.
        private void bunker() {
            floor(RegionBlocks.GLASSED_SAND.get(), Blocks.SMOOTH_SANDSTONE);
            for (int x = 2; x <= 8; x++) {
                for (int z = 5; z <= 11; z++) {
                    boolean edge = x == 2 || x == 8 || z == 5 || z == 11;
                    put(x, 0, z, Blocks.SMOOTH_STONE);
                    boolean slit = z == 5 && x >= 6 && x <= 7;
                    for (int y = 1; y <= 3; y++) {
                        if (!edge || x == 4 && z == 5 && y < 3 || slit && y == 2) continue;
                        put(x, y, z, hash(x, y, z) < 0.15f ? Blocks.CRACKED_STONE_BRICKS : Blocks.LIGHT_GRAY_CONCRETE);
                    }
                    if (hash(x, 9, z) < 0.92f) put(x, 4, z, edge ? Blocks.STONE_BRICK_SLAB : Blocks.LIGHT_GRAY_CONCRETE);
                }
            }
            loot(3, 1, 10, Direction.NORTH, "test_bunker");
            put(5, 1, 10, Blocks.LEVER.defaultBlockState().setValue(net.minecraft.world.level.block.LeverBlock.FACE, net.minecraft.world.level.block.state.properties.AttachFace.FLOOR));
            put(6, 1, 10, Blocks.IRON_BLOCK);
            put(7, 1, 10, Blocks.REDSTONE_LAMP);
            put(7, 1, 9, WastelandMaterials.SCRAP_HEAP.get());
            for (int[] at : new int[][]{{2, 1}, {6, 2}, {10, 1}}) {
                put(at[0], 1, at[1], Blocks.SPRUCE_FENCE);
                put(at[0], 2, at[1], Blocks.HAY_BLOCK);
                put(at[0], 3, at[1], Blocks.CARVED_PUMPKIN);
            }
            for (int y = 1; y <= 6; y++) put(11, y, 9, Blocks.IRON_BARS);
            put(11, 7, 9, Blocks.LIGHTNING_ROD);
        }

        private void dump() {
            floor(Blocks.PACKED_MUD, RegionBlocks.TOXIC_SLUDGE.get());
            car(1, 1, 0, true, Blocks.YELLOW_TERRACOTTA);
            for (int x = 5; x <= 11; x++) {
                for (int z = 3; z <= 10; z++) {
                    float roll = hash(x, 20, z);
                    if (roll > 0.5f || x == 8 && z >= 9) continue;
                    Direction.Axis axis = roll < 0.25f ? Direction.Axis.Y : roll < 0.4f ? Direction.Axis.X : Direction.Axis.Z;
                    put(x, 1, z, RegionBlocks.WASTE_BARREL.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis));
                    if (roll < 0.12f) put(x, 2, z, RegionBlocks.WASTE_BARREL.get());
                }
            }
            loot(8, 1, 11, Direction.SOUTH, "waste_dump");
            for (int x : new int[]{4, 8}) for (int y = 1; y <= 3; y++) put(x, y, 0, Blocks.SPRUCE_FENCE);
            for (int x = 4; x <= 8; x++) for (int y = 3; y <= 4; y++) put(x, y, 0, Blocks.YELLOW_TERRACOTTA);
            BlockPos sign = world(6, 3, 0);
            for (Direction side : new Direction[]{turn.rotate(Direction.NORTH), turn.rotate(Direction.SOUTH)}) bigText(sign, sign.getX() + 0.5 + side.getStepX() * 0.53, sign.getY() + 0.3, sign.getZ() + 0.5 + side.getStepZ() * 0.53, side.toYRot(),
                    Component.literal("DANGER\nTOXIC WASTE").withStyle(net.minecraft.ChatFormatting.BLACK), 2.4f, 0);
        }

        // Only the chimney and the corners are still whole
        private void cabin() {
            floor(Blocks.GRAVEL, Blocks.PACKED_MUD); // no trees on these
            for (int x = 2; x <= 10; x++) {
                for (int z = 3; z <= 10; z++) {
                    boolean edgeX = x == 2 || x == 10, edgeZ = z == 3 || z == 10;
                    put(x, 0, z, hash(x, 2, z) < 0.7f ? Blocks.DARK_OAK_PLANKS : Blocks.GRAVEL);
                    if (!edgeX && !edgeZ) {
                        if (hash(x, 3, z) < 0.35f) put(x, 1, z, WastelandMaterials.ASH.get());
                        continue;
                    }
                    if (z == 3 && x == 5) continue;
                    int height = edgeX && edgeZ ? 4 : (int) (smooth(x, 4, z, 3) * 5.5f);
                    for (int y = 1; y <= height; y++) {
                        put(x, y, z, edgeX && edgeZ ? RegionBlocks.CHARRED_LOG.get() : hash(x, y, z) < 0.08f ? RegionBlocks.SMOLDERING_LOG.get() : RegionBlocks.CHARRED_WOOD.get());
                    }
                }
            }
            for (int y = 1; y <= 7; y++) for (int z = 6; z <= 7; z++) put(9, y, z, worn(Blocks.STONE_BRICKS, 9, y, z));
            put(8, 1, 6, Blocks.CAMPFIRE.defaultBlockState().setValue(net.minecraft.world.level.block.CampfireBlock.LIT, false));
            put(3, 1, 4, Blocks.CRAFTING_TABLE);
            put(4, 1, 7, RegionBlocks.CHARRED_FENCE.get());
            loot(3, 1, 9, Direction.NORTH, "burned_cabin");
        }
    }
}
