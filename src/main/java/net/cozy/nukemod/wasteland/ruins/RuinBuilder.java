package net.cozy.nukemod.wasteland.ruins;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.block.UraniumBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Draws one {@link RuinPiece}. Positions are local to the piece: x and z start at a corner, the
 * front of a lot is at z = 0, and y = 0 is the ground layer.
 */
class RuinBuilder {

    private static final int LOT = RuinsStructure.LOT;
    private static final int ROAD = RuinsStructure.ROAD;

    private static final ResourceLocation HOUSE_LOOT = new ResourceLocation(NukeMod.MOD_ID, "chests/ruined_house");
    private static final ResourceLocation CITY_LOOT = new ResourceLocation(NukeMod.MOD_ID, "chests/ruined_city");

    private static final Block[] OFFICE_WALLS = {Blocks.LIGHT_GRAY_CONCRETE, Blocks.GRAY_CONCRETE, Blocks.STONE_BRICKS,
            Blocks.WHITE_TERRACOTTA, Blocks.POLISHED_ANDESITE};
    private static final Block[] BRICK_WALLS = {Blocks.BRICKS, Blocks.BRICKS, Blocks.BROWN_TERRACOTTA, Blocks.MUD_BRICKS,
            Blocks.STONE_BRICKS};
    private static final Block[] HOUSE_WALLS = {Blocks.WHITE_TERRACOTTA, Blocks.SPRUCE_PLANKS, Blocks.BRICKS,
            Blocks.LIGHT_BLUE_TERRACOTTA, Blocks.OAK_PLANKS, Blocks.YELLOW_TERRACOTTA, Blocks.LIGHT_GRAY_TERRACOTTA};
    private static final Block[] ROOFS = {Blocks.DARK_OAK_STAIRS, Blocks.DEEPSLATE_TILE_STAIRS, Blocks.SPRUCE_STAIRS,
            Blocks.COBBLED_DEEPSLATE_STAIRS};
    private static final Block[] DEBRIS = {Blocks.COBBLESTONE, Blocks.CRACKED_STONE_BRICKS, Blocks.ANDESITE, Blocks.STONE};
    private static final Block[] CAR_COLORS = {Blocks.RED_TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.CYAN_TERRACOTTA,
            Blocks.BROWN_TERRACOTTA, Blocks.LIGHT_GRAY_CONCRETE, Blocks.WEATHERED_CUT_COPPER, Blocks.BLUE_TERRACOTTA};

    private final RuinPiece piece;
    private final WorldGenLevel level;
    private final BoundingBox chunk;
    private final BoundingBox box;
    private final RandomSource random; // gives the same numbers in every chunk

    RuinBuilder(RuinPiece piece, WorldGenLevel level, BoundingBox chunk) {
        this.piece = piece;
        this.level = level;
        this.chunk = chunk;
        this.box = piece.getBoundingBox();
        this.random = RandomSource.create(piece.seed);
    }

    void build() {
        prepareGround();
        switch (piece.kind) {
            case OFFICE -> {
                pave();
                tower(2, 2, 18, 18, pick(OFFICE_WALLS), 4, CITY_LOOT);
            }
            case APARTMENTS -> {
                pave();
                tower(3, 3, 16, 15, pick(BRICK_WALLS), 3, HOUSE_LOOT);
            }
            case SHOP -> {
                pave();
                tower(2, 4, 18, 14, pick(BRICK_WALLS), 6, CITY_LOOT);
            }
            case HOUSE -> house();
            case GAS_STATION -> gasStation();
            case PARKING -> parking();
            case PARK -> park();
            case RUBBLE -> rubble();
            case CRATER -> crater();
            case ROAD_X, ROAD_Z -> road();
            case CROSSING -> crossing();
        }
        if (!isRoad()) {
            wildlife();
        }
    }

    // ---------------------------------------------------------------- ground

    // Clear the terrain above street level and fill holes below it
    private void prepareGround() {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = Math.max(box.minX(), chunk.minX()); x <= Math.min(box.maxX(), chunk.maxX()); x++) {
            for (int z = Math.max(box.minZ(), chunk.minZ()); z <= Math.min(box.maxZ(), chunk.maxZ()); z++) {
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                for (int y = box.minY() + 1; y <= top; y++) {
                    level.setBlock(pos.set(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                Block surface = smooth(x, 0, z, 7) > 0.5f ? Blocks.COARSE_DIRT : Blocks.DIRT;
                level.setBlock(pos.set(x, box.minY(), z), surface.defaultBlockState(), Block.UPDATE_CLIENTS);
                for (int y = box.minY() - 1; y > box.minY() - 20; y--) {
                    BlockState state = level.getBlockState(pos.set(x, y, z));
                    if (state.getFluidState().isEmpty() && !state.canBeReplaced()) continue;
                    level.setBlock(pos, Blocks.DIRT.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    private void pave() {
        for (int x = 0; x < LOT; x++) {
            for (int z = 0; z < LOT; z++) {
                if (smooth(x, 3, z, 4) < 0.68f) put(x, 0, z, worn(Blocks.SMOOTH_STONE, x, 0, z));
                scatterDebris(x, z, 0.04f);
            }
        }
    }

    private void scatterDebris(int x, int z, float chance) {
        float roll = hash(x, 901, z);
        if (roll < chance * 0.4f) {
            put(x, 1, z, DEBRIS[(int) (hash(x, 902, z) * DEBRIS.length)].defaultBlockState());
        } else if (roll < chance) {
            put(x, 1, z, (roll < chance * 0.7f ? Blocks.COBBLESTONE_SLAB : Blocks.STONE_SLAB).defaultBlockState());
        }
    }

    // ---------------------------------------------------------------- buildings

    /** Offices, apartments and shops: floors stacked on each other, with the top torn off. */
    private void tower(int x0, int z0, int width, int depth, Block wall, int windowWidth, ResourceLocation loot) {
        int floorHeight = piece.kind.floorHeight;
        int height = piece.floors * floorHeight;
        int x1 = x0 + width - 1;
        int z1 = z0 + depth - 1;
        boolean small = piece.floors <= 2;

        // One corner has collapsed further than the rest
        int cornerX = random.nextBoolean() ? x0 : x1;
        int cornerZ = random.nextBoolean() ? z0 : z1;
        float cornerRadius = width * (0.45f + random.nextFloat() * 0.45f);
        float raggedness = small ? 0.35f : 0.3f + random.nextFloat() * 0.2f;
        int door = (x0 + x1) / 2;

        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                float distance = Mth.sqrt((x - cornerX) * (x - cornerX) + (z - cornerZ) * (z - cornerZ));
                float collapse = Math.max(0, 1 - distance / cornerRadius) * 0.65f;
                int cut = Math.round(height * (1 - smooth(x, 17, z, 6) * raggedness - collapse));
                cut = Math.max(cut, 1);

                boolean edgeX = x == x0 || x == x1;
                boolean edgeZ = z == z0 || z == z1;
                boolean outside = edgeX || edgeZ;
                int along = edgeX ? z - z0 : x - x0;
                boolean corner = edgeX && edgeZ;
                boolean pillar = outside
                        ? corner || along % windowWidth == 0
                        : (x - x0) % 6 == 5 && (z - z0) % 6 == 5;
                boolean stairwell = x >= x0 + 1 && x <= x0 + 2 && z >= z0 + 2 && z < z0 + 2 + floorHeight;

                put(x, 0, z, worn(Blocks.SMOOTH_STONE, x, 0, z));
                for (int y = 1; y <= height; y++) {
                    int inFloor = y % floorHeight;
                    if (y > cut) {
                        // Bent steel sticks out of broken pillars
                        if (pillar && y <= cut + 2 && hash(x, 40, z) < 0.6f) put(x, y, z, Blocks.IRON_BARS.defaultBlockState());
                        if (y > cut + 2) break;
                        continue;
                    }
                    if (pillar) {
                        put(x, y, z, worn(wall, x, y, z));
                    } else if (outside) {
                        boolean doorway = z == z0 && Math.abs(x - door) <= 1 && y <= 3;
                        if (doorway || isHole(x, y, z, 0.22f)) continue;
                        boolean window = inFloor >= 2 && inFloor < floorHeight;
                        if (!window) {
                            put(x, y, z, worn(wall, x, y, z));
                        } else if (hash(x, y, z) < 0.3f) {
                            put(x, y, z, Blocks.GRAY_STAINED_GLASS_PANE.defaultBlockState());
                        }
                    } else if (inFloor == 0 && !stairwell && !isHole(x, y, z, 0.27f)) {
                        put(x, y, z, worn(Blocks.SMOOTH_STONE, x, y, z));
                    } else if (inFloor == 1 && !stairwell && (y == 1 || !isHole(x, y - 1, z, 0.27f))) {
                        clutter(x, y, z, loot);
                    }
                }
                if (cut < height * 0.6f && !stairwell) pileOn(x, z, 2);
            }
        }

        for (int floor = 0; floor < piece.floors; floor++) {
            for (int step = 0; step < floorHeight; step++) {
                boolean up = floor % 2 == 0;
                int x = x0 + (up ? 1 : 2);
                int z = z0 + 2 + (up ? step : floorHeight - 1 - step);
                int y = floor * floorHeight + 1 + step;
                if (hash(x, y, z) < 0.07f || y > height * 0.75f) continue;
                put(x, y, z, Blocks.STONE_BRICK_STAIRS.defaultBlockState()
                        .setValue(StairBlock.FACING, up ? Direction.SOUTH : Direction.NORTH));
            }
        }
    }

    // Old furniture, trash and the occasional chest
    private void clutter(int x, int y, int z, ResourceLocation loot) {
        float roll = hash(x, y + 500, z);
        if (roll < 0.0015f) {
            chest(x, y, z, Direction.NORTH, loot);
        } else if (roll < 0.016f) {
            put(x, y, z, Blocks.BOOKSHELF.defaultBlockState());
        } else if (roll < 0.032f) {
            put(x, y, z, Blocks.DARK_OAK_SLAB.defaultBlockState());
        } else if (roll < 0.045f) {
            put(x, y, z, Blocks.COBWEB.defaultBlockState());
        } else if (roll < 0.075f) {
            put(x, y, z, Blocks.COBBLESTONE_SLAB.defaultBlockState());
        } else if (roll < 0.085f) {
            put(x, y, z, Blocks.BARREL.defaultBlockState());
        }
    }

    private void house() {
        Block wall = pick(HOUSE_WALLS);
        Block roof = pick(ROOFS);
        int x0 = 4, x1 = 15, z0 = 7, z1 = 16;
        int floorHeight = piece.kind.floorHeight;
        int height = piece.floors * floorHeight;
        boolean gutted = random.nextFloat() < 0.3f; // only the lower walls are left
        float damage = 0.14f + random.nextFloat() * 0.18f;
        boolean car = random.nextFloat() < 0.6f;
        Block carColor = pick(CAR_COLORS);
        int carZ = 1 + random.nextInt(3);
        int door = 9;

        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                int cut = gutted ? 1 + Math.round(smooth(x, 23, z, 4) * 5) : 99;
                boolean edgeX = x == x0 || x == x1;
                boolean edgeZ = z == z0 || z == z1;
                boolean corner = edgeX && edgeZ;
                boolean stairwell = piece.floors > 1 && x >= x0 + 1 && x <= x0 + 2 && z >= z0 + 2 && z < z0 + 2 + floorHeight;

                put(x, 0, z, worn(Blocks.SPRUCE_PLANKS, x, 0, z));
                for (int y = 1; y <= Math.min(height, cut); y++) {
                    int inFloor = y % floorHeight;
                    if (corner) {
                        put(x, y, z, Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState());
                    } else if (edgeX || edgeZ) {
                        if (z == z0 && x == door && y <= 2) continue;
                        if (isHole(x, y, z, damage)) continue;
                        int along = edgeX ? z - z0 : x - x0;
                        boolean window = (inFloor == 2 || inFloor == 3) && along % 4 >= 2;
                        if (!window) {
                            put(x, y, z, wall.defaultBlockState());
                        } else if (hash(x, y, z) < 0.35f) {
                            put(x, y, z, Blocks.GLASS_PANE.defaultBlockState());
                        }
                    } else if (inFloor == 0 && !stairwell && !isHole(x, y, z, damage + 0.06f)) {
                        put(x, y, z, Blocks.SPRUCE_PLANKS.defaultBlockState());
                    }
                }
                if (gutted && hash(x, 77, z) < 0.12f) put(x, 1, z, Blocks.SPRUCE_SLAB.defaultBlockState());
            }
        }

        if (!gutted) {
            gableRoof(x0, x1, z0, z1, height, wall, roof, damage + 0.1f);
            if (hash(1, 60, 1) < 0.5f) {
                BlockState frontDoor = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH);
                put(door, 1, z0, frontDoor);
                put(door, 2, z0, frontDoor.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
            }
        }
        for (int step = 0; piece.floors > 1 && step < floorHeight; step++) {
            put(x0 + 1, 1 + step, z0 + 2 + step,
                    Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
        }
        furnish(x1, z1);
        yard(door);
        if (car) car(17, carZ, true, carColor);
    }

    private void gableRoof(int x0, int x1, int z0, int z1, int height, Block wall, Block roof, float damage) {
        BlockState front = roof.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH);
        BlockState back = roof.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH);
        for (int rise = 0; z0 - 1 + rise <= z1 + 1 - rise; rise++) {
            int zFront = z0 - 1 + rise;
            int zBack = z1 + 1 - rise;
            int y = height + rise;
            for (int x = x0 - 1; x <= x1 + 1; x++) {
                if (!isHole(x, y, zFront, damage)) put(x, y, zFront, front);
                if (!isHole(x, y, zBack, damage)) put(x, y, zBack, back);
            }
            for (int z = zFront + 1; z < zBack; z++) {
                if (rise == 0) break;
                if (!isHole(x0, y, z, damage)) put(x0, y, z, wall.defaultBlockState());
                if (!isHole(x1, y, z, damage)) put(x1, y, z, wall.defaultBlockState());
            }
        }
    }

    private void furnish(int x1, int z1) {
        if (hash(2, 61, 2) < 0.75f) chest(x1 - 1, 1, z1 - 1, Direction.NORTH, HOUSE_LOOT);
        if (hash(3, 61, 3) < 0.6f) put(x1 - 2, 1, z1 - 1, Blocks.FURNACE.defaultBlockState());
        if (hash(4, 61, 4) < 0.6f) put(x1 - 3, 1, z1 - 1, Blocks.CRAFTING_TABLE.defaultBlockState());
        if (hash(5, 61, 5) < 0.5f) put(x1 - 4, 1, z1 - 1, Blocks.CAULDRON.defaultBlockState());
        if (hash(6, 61, 6) < 0.5f) put(x1 - 1, 1, z1 - 4, Blocks.BOOKSHELF.defaultBlockState());
        if (hash(7, 61, 7) < 0.6f) {
            BlockState bed = Blocks.BROWN_BED.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST);
            put(x1 - 2, 1, z1 - 7, bed.setValue(BedBlock.PART, BedPart.FOOT));
            put(x1 - 1, 1, z1 - 7, bed.setValue(BedBlock.PART, BedPart.HEAD));
        }
        for (int i = 0; i < 4; i++) {
            put(6 + (int) (hash(i, 62, 0) * 8), 2 + (i & 1), z1 - 2 - i, Blocks.COBWEB.defaultBlockState());
        }
    }

    private void yard(int door) {
        for (int z = 0; z < 7; z++) {
            if (hash(door, 63, z) < 0.8f) put(door, 0, z, Blocks.ANDESITE.defaultBlockState());
        }
        for (int x = 16; x <= 20; x++) {
            for (int z = 0; z < 12; z++) {
                if (smooth(x, 64, z, 3) < 0.65f) put(x, 0, z, worn(Blocks.LIGHT_GRAY_CONCRETE, x, 0, z));
            }
        }
        // A broken fence around the back
        for (int i = 0; i < LOT; i++) {
            if (smooth(i, 65, 0, 3) < 0.55f) put(i, 1, LOT - 1, Blocks.SPRUCE_FENCE.defaultBlockState());
            if (i > 8 && smooth(i, 65, 9, 3) < 0.55f) put(0, 1, i, Blocks.SPRUCE_FENCE.defaultBlockState());
            if (i > 12 && smooth(i, 65, 18, 3) < 0.55f) put(LOT - 1, 1, i, Blocks.SPRUCE_FENCE.defaultBlockState());
        }
        // Mailbox
        put(door - 2, 1, 0, Blocks.SPRUCE_FENCE.defaultBlockState());
        put(door - 2, 2, 0, Blocks.IRON_TRAPDOOR.defaultBlockState());
        for (int x = 0; x < 4; x++) {
            for (int z = 0; z < LOT - 1; z++) scatterDebris(x, z, 0.02f);
        }
    }

    private void gasStation() {
        pave();
        // Canopy over the pumps
        for (int x = 3; x <= 18; x++) {
            for (int z = 2; z <= 9; z++) {
                boolean rim = x == 3 || x == 18 || z == 2 || z == 9;
                if (!isHole(x, 6, z, 0.3f)) {
                    put(x, 6, z, (rim ? Blocks.RED_TERRACOTTA : Blocks.WHITE_CONCRETE).defaultBlockState());
                }
            }
        }
        for (int x : new int[]{5, 16}) {
            for (int z : new int[]{4, 7}) {
                for (int y = 1; y <= 5; y++) put(x, y, z, worn(Blocks.LIGHT_GRAY_CONCRETE, x, y, z));
            }
        }
        for (int x : new int[]{8, 13}) {
            put(x, 1, 5, Blocks.RED_TERRACOTTA.defaultBlockState());
            put(x, 2, 5, Blocks.DISPENSER.defaultBlockState());
            put(x, 1, 6, Blocks.SMOOTH_STONE_SLAB.defaultBlockState());
        }
        // Small store behind it
        for (int x = 4; x <= 17; x++) {
            for (int z = 13; z <= 19; z++) {
                boolean outside = x == 4 || x == 17 || z == 13 || z == 19;
                for (int y = 1; y <= 4; y++) {
                    if (isHole(x, y, z, 0.24f)) continue;
                    if (y == 4) {
                        put(x, y, z, worn(Blocks.SMOOTH_STONE, x, y, z));
                    } else if (outside && !(z == 13 && (x == 10 || x == 11))) {
                        boolean glass = z == 13 && x > 4 && x < 17 && y > 1;
                        if (!glass) put(x, y, z, worn(Blocks.WHITE_TERRACOTTA, x, y, z));
                        else if (hash(x, y, z) < 0.3f) put(x, y, z, Blocks.GLASS_PANE.defaultBlockState());
                    }
                }
                if (!outside) {
                    if (z == 16 && x % 3 != 0) put(x, 1, z, Blocks.BARREL.defaultBlockState());
                    else clutter(x, 1, z, CITY_LOOT);
                }
            }
        }
        chest(16, 1, 18, Direction.NORTH, CITY_LOOT);
        car(10, 3, true, pick(CAR_COLORS));
    }

    private void parking() {
        for (int x = 0; x < LOT; x++) {
            for (int z = 0; z < LOT; z++) {
                boolean line = x % 5 == 0 && (z < 8 || z > 13);
                asphalt(x, z, line ? Blocks.WHITE_CONCRETE : Blocks.GRAY_CONCRETE);
            }
        }
        for (int bay = 0; bay < 4; bay++) {
            if (random.nextFloat() < 0.65f) car(bay * 5 + 1, 1, true, pick(CAR_COLORS));
            if (random.nextFloat() < 0.65f) car(bay * 5 + 1, 15, true, pick(CAR_COLORS));
        }
    }

    // A dried-out park around a fountain that still holds glowing water
    private void park() {
        int center = LOT / 2;
        for (int x = 0; x < LOT; x++) {
            for (int z = 0; z < LOT; z++) {
                boolean path = Math.abs(x - center) <= 1 || Math.abs(z - center) <= 1;
                if (path && smooth(x, 5, z, 3) < 0.68f) put(x, 0, z, worn(Blocks.STONE_BRICKS, x, 0, z));
                double distance = Math.hypot(x - center, z - center);
                if (distance < 4.6) {
                    put(x, 0, z, Blocks.STONE_BRICKS.defaultBlockState());
                    if (distance >= 3.5) put(x, 1, z, worn(Blocks.STONE_BRICKS, x, 1, z));
                    else put(x, 1, z, Blocks.WATER.defaultBlockState());
                }
            }
        }
        for (int y = 1; y <= 3; y++) put(center, y, center, worn(Blocks.CHISELED_STONE_BRICKS, center, y, center));
        for (int side : new int[]{4, 17}) {
            for (int i = 0; i < 3; i++) {
                put(side + i - 1, 1, center - 3, Blocks.SPRUCE_STAIRS.defaultBlockState()
                        .setValue(StairBlock.FACING, Direction.NORTH));
            }
            lamp(side, center + 3);
        }
    }

    // All that is left of a building: a heap of debris and bits of wall
    private void rubble() {
        pave();
        for (int x = 1; x < LOT - 1; x++) {
            for (int z = 1; z < LOT - 1; z++) {
                float edge = Math.min(Math.min(x, LOT - 1 - x), Math.min(z, LOT - 1 - z)) / 5f;
                int height = Math.round(smooth(x, 31, z, 5) * 6 * Math.min(1, edge));
                for (int y = 1; y <= height; y++) {
                    put(x, y, z, DEBRIS[(int) (hash(x, y, z) * DEBRIS.length)].defaultBlockState());
                }
                boolean wall = (x == 3 || x == 18) && z >= 3 && z <= 18 || (z == 3 || z == 18) && x >= 3 && x <= 18;
                int wallHeight = Math.round(smooth(x, 32, z, 4) * 9) - 1;
                for (int y = 1; wall && y <= wallHeight; y++) put(x, y, z, worn(Blocks.BRICKS, x, y, z));
                if (hash(x, 33, z) < 0.03f) put(x, height + 1, z, Blocks.IRON_BARS.defaultBlockState());
            }
        }
        chest(11, 1 + Math.round(smooth(11, 31, 11, 5) * 6), 11, Direction.NORTH, CITY_LOOT);
    }

    // Something landed here. The bottom is still radioactive.
    private void crater() {
        double center = (LOT - 1) / 2.0;
        for (int x = 0; x < LOT; x++) {
            for (int z = 0; z < LOT; z++) {
                double distance = Math.hypot(x - center, z - center) + smooth(x, 51, z, 4) * 2;
                int depth = (int) Math.round(7 * (1 - distance * distance / 100));
                if (depth > 0) {
                    for (int y = 0; y > -depth; y--) put(x, y, z, Blocks.AIR.defaultBlockState());
                    float roll = hash(x, 52, z);
                    Block floor = roll < 0.35f ? Blocks.BLACKSTONE : roll < 0.6f ? Blocks.BASALT
                            : roll < 0.63f ? Blocks.MAGMA_BLOCK : Blocks.COARSE_DIRT;
                    if (distance < 4 && roll > 0.7f) floor = UraniumBlocks.RADIOACTIVE_URANIUM_ORE.get();
                    put(x, -depth, z, floor.defaultBlockState());
                    put(x, -depth - 1, z, Blocks.STONE.defaultBlockState());
                } else if (distance < 12.5 && hash(x, 53, z) < 0.5f) {
                    put(x, 1, z, Blocks.COARSE_DIRT.defaultBlockState());
                } else {
                    scatterDebris(x, z, 0.1f);
                }
            }
        }
    }

    // ---------------------------------------------------------------- streets

    private void road() {
        for (int x = 0; x < ROAD; x++) {
            for (int z = 0; z < LOT; z++) {
                boolean sidewalk = x == 0 || x == ROAD - 1;
                if (sidewalk) {
                    put(x, 0, z, worn(Blocks.SMOOTH_STONE, x, 0, z));
                } else {
                    asphalt(x, z, x == ROAD / 2 && z % 5 < 3 ? Blocks.YELLOW_TERRACOTTA : Blocks.GRAY_CONCRETE);
                }
                scatterDebris(x, z, 0.025f);
            }
        }
        lamp(0, 5);
        lamp(ROAD - 1, 16);
        if (random.nextFloat() < 0.4f) {
            car(1 + random.nextInt(3), 1 + random.nextInt(13), true, pick(CAR_COLORS));
        }
    }

    private void crossing() {
        for (int x = 0; x < ROAD; x++) {
            for (int z = 0; z < ROAD; z++) {
                boolean corner = (x == 0 || x == ROAD - 1) && (z == 0 || z == ROAD - 1);
                if (corner) put(x, 0, z, Blocks.SMOOTH_STONE.defaultBlockState());
                else asphalt(x, z, Blocks.GRAY_CONCRETE);
            }
        }
    }

    // Cracked road surface with dirt showing through
    private void asphalt(int x, int z, Block block) {
        float wear = smooth(x, 70, z, 4);
        if (wear > 0.74f) return;
        float roll = hash(x, 71, z);
        Block result = roll < 0.06f ? Blocks.COBBLESTONE : roll < 0.12f ? Blocks.COBBLED_DEEPSLATE
                : roll < 0.2f ? Blocks.CYAN_TERRACOTTA : block;
        put(x, 0, z, result.defaultBlockState());
    }

    private void lamp(int x, int z) {
        int height = hash(x, 80, z) < 0.35f ? 2 : 5; // some have snapped
        for (int y = 1; y <= height; y++) put(x, y, z, Blocks.POLISHED_DEEPSLATE_WALL.defaultBlockState());
        if (height == 5) put(x, 6, z, Blocks.REDSTONE_LAMP.defaultBlockState());
    }

    // A rusted wreck, 3 wide and 6 long
    private void car(int x0, int z0, boolean alongZ, Block color) {
        for (int side = 0; side < 3; side++) {
            for (int length = 0; length < 6; length++) {
                int x = x0 + (alongZ ? side : length);
                int z = z0 + (alongZ ? length : side);
                boolean wheel = side != 1 && (length == 1 || length == 4);
                put(x, 1, z, (wheel ? Blocks.COAL_BLOCK : color).defaultBlockState());
                boolean cabin = length >= 2 && length <= 4;
                if (cabin && hash(x, 81, z) < 0.75f) {
                    put(x, 2, z, side == 1 && length == 3 ? color.defaultBlockState()
                            : Blocks.GRAY_STAINED_GLASS.defaultBlockState());
                }
            }
        }
    }

    // ---------------------------------------------------------------- wildlife

    private void wildlife() {
        if (random.nextFloat() > 0.45f) return;
        EntityType<? extends Mob> type = switch (random.nextInt(10)) {
            case 0, 1, 2 -> EntityType.WOLF;
            case 3, 4 -> EntityType.CAT;
            case 5 -> EntityType.FOX;
            case 6 -> EntityType.RABBIT;
            case 7 -> EntityType.CHICKEN;
            case 8 -> EntityType.PIG;
            default -> EntityType.COW;
        };
        int count = 1 + random.nextInt(3);
        for (int i = 0; i < count; i++) {
            BlockPos pos = world(1 + random.nextInt(LOT - 2), 1, random.nextInt(2));
            if (!chunk.isInside(pos) || !level.getBlockState(pos).isAir() || !level.getBlockState(pos.above()).isAir()) continue;
            Mob mob = type.create(level.getLevel());
            if (mob == null) continue;
            mob.setPersistenceRequired();
            mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, hash(i, 90, 0) * 360, 0);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null, null);
            level.addFreshEntityWithPassengers(mob);
        }
    }

    // ---------------------------------------------------------------- tools

    private boolean isRoad() {
        return piece.kind.ordinal() >= RuinPiece.Kind.ROAD_X.ordinal();
    }

    private BlockPos world(int x, int y, int z) {
        int last = LOT - 1;
        if (piece.kind == RuinPiece.Kind.ROAD_X) {
            return new BlockPos(box.minX() + z, box.minY() + y, box.minZ() + x);
        }
        return switch (piece.facing) {
            case NONE -> new BlockPos(box.minX() + x, box.minY() + y, box.minZ() + z);
            case CLOCKWISE_90 -> new BlockPos(box.minX() + last - z, box.minY() + y, box.minZ() + x);
            case CLOCKWISE_180 -> new BlockPos(box.minX() + last - x, box.minY() + y, box.minZ() + last - z);
            case COUNTERCLOCKWISE_90 -> new BlockPos(box.minX() + z, box.minY() + y, box.minZ() + last - x);
        };
    }

    @SuppressWarnings("deprecation")
    private void put(int x, int y, int z, BlockState state) {
        BlockPos pos = world(x, y, z);
        if (!chunk.isInside(pos)) return;
        level.setBlock(pos, state.rotate(piece.facing), Block.UPDATE_CLIENTS);

        // These connect to their neighbors, which Minecraft works out once the chunk is complete
        Block block = state.getBlock();
        if (block instanceof CrossCollisionBlock || block instanceof WallBlock || block instanceof StairBlock) {
            level.getChunk(pos).markPosForPostprocessing(pos);
        }
    }

    private void chest(int x, int y, int z, Direction facing, ResourceLocation loot) {
        put(x, y, z, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing));
        BlockPos pos = world(x, y, z);
        if (chunk.isInside(pos) && level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity container) {
            container.setLootTable(loot, piece.seed ^ pos.asLong());
        }
    }

    private void pileOn(int x, int z, int max) {
        int height = Math.round(smooth(x, 34, z, 3) * (max + 1)) - 1;
        for (int y = 1; y <= height; y++) {
            put(x, y, z, DEBRIS[(int) (hash(x, y, z) * DEBRIS.length)].defaultBlockState());
        }
    }

    private Block pick(Block[] options) {
        return options[random.nextInt(options.length)];
    }

    // Mostly the given block, with some damaged ones mixed in
    private BlockState worn(Block block, int x, int y, int z) {
        float roll = hash(x, y + 300, z);
        if (roll > 0.14f) return block.defaultBlockState();
        if (block == Blocks.STONE_BRICKS) return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        if (block == Blocks.SPRUCE_PLANKS) return Blocks.COARSE_DIRT.defaultBlockState();
        return (roll < 0.05f ? Blocks.COBBLESTONE : roll < 0.1f ? Blocks.ANDESITE : Blocks.STONE).defaultBlockState();
    }

    private boolean isHole(int x, int y, int z, float amount) {
        return smooth(x, y, z, 4) < amount;
    }

    /** A random number from 0 to 1 that is always the same for the same position. */
    private float hash(int x, int y, int z) {
        long h = piece.seed + x * 0x9E3779B97F4A7C15L + y * 0xC2B2AE3D27D4EB4FL + z * 0x165667B19E3779F9L;
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return ((h ^ (h >>> 31)) >>> 40) / (float) (1 << 24);
    }

    /** Like {@link #hash}, but nearby positions get similar numbers. */
    private float smooth(int x, int y, int z, int scale) {
        int cx = Math.floorDiv(x, scale), cy = Math.floorDiv(y, scale), cz = Math.floorDiv(z, scale);
        float fx = (float) Mth.smoothstep(Math.floorMod(x, scale) / (double) scale);
        float fy = (float) Mth.smoothstep(Math.floorMod(y, scale) / (double) scale);
        float fz = (float) Mth.smoothstep(Math.floorMod(z, scale) / (double) scale);
        return (float) Mth.lerp3(fx, fy, fz,
                hash(cx, cy, cz), hash(cx + 1, cy, cz), hash(cx, cy + 1, cz), hash(cx + 1, cy + 1, cz),
                hash(cx, cy, cz + 1), hash(cx + 1, cy, cz + 1), hash(cx, cy + 1, cz + 1), hash(cx + 1, cy + 1, cz + 1));
    }
}
