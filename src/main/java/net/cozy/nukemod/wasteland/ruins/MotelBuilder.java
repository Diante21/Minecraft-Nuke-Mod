package net.cozy.nukemod.wasteland.ruins;

import net.cozy.nukemod.creatures.CreatureTypes;
import net.cozy.nukemod.entities.ModEntities;
import net.cozy.nukemod.materials.WastelandMaterials;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Two floors of rooms around a parking lot, with an office, a pool and a big sign. */
class MotelBuilder extends LandmarkBuilder {

    MotelBuilder(LandmarkPiece piece, WorldGenLevel level, BoundingBox chunk) {
        super(piece, level, chunk);
    }

    private static final String[] NAMES = {"Last Oasis", "Sunset", "Starlite", "Blue Moon", "Desert Rose", "Atomic Inn"};
    private static final int ROOMS = 5, ROOM = 6; // rooms on each floor, and how far apart their walls are
    private static final int LEFT = 10, RIGHT = LEFT + ROOMS * ROOM;
    private static final int FRONT = 22, BACK = 30;
    private static final int STOREY = 4;

    @Override
    void build() {
        prepareGround(piece.getBoundingBox());
        Block paint = pick(new Block[]{Blocks.CYAN_TERRACOTTA, Blocks.PINK_TERRACOTTA, Blocks.YELLOW_TERRACOTTA, Blocks.LIGHT_BLUE_TERRACOTTA});
        ground();
        pool();
        rooms(paint);
        walkway();
        office(paint);
        sign();
        car(18, 9, 0, true, pick(CAR_COLORS));
        car(26, 10, 0, true, pick(CAR_COLORS));
        car(34, 8, 0, true, pick(CAR_COLORS));
        for (int[] at : new int[][]{{24, 8}, {31, 16}, {8, 15}}) inhabitant(ModEntities.SMART_ZOMBIE.get(), at[0], 1, at[1]);
        inhabitant(CreatureTypes.RADROACH.get(), 5, 1, 27);
        inhabitant(CreatureTypes.RADROACH.get(), 6, 1, 26);
    }

    // Nothing that dead trees grow on
    private void ground() {
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                float roll = hash(x, 1, z);
                boolean parking = x >= 14 && z <= 17;
                boolean line = x % 4 == 1 && z >= 8 && z <= 14;
                put(x, 0, z, parking ? (roll < 0.1f ? Blocks.COBBLED_DEEPSLATE : line ? Blocks.WHITE_CONCRETE : Blocks.GRAY_CONCRETE)
                        : z >= 18 && z <= 21 ? (roll < 0.1f ? Blocks.COBBLESTONE : Blocks.SMOOTH_STONE)
                        : smooth(x, 1, z, 5) < 0.6f ? Blocks.PACKED_MUD : Blocks.GRAVEL);
                put(x, -1, z, Blocks.DIRT); // gravel falls
            }
        }
    }

    // Three deep, with one of dirty water left in it
    private void pool() {
        for (int x = 1; x <= 12; x++) {
            for (int z = 3; z <= 13; z++) {
                boolean inside = x >= 3 && x <= 10 && z >= 5 && z <= 11;
                for (int y = -4; y <= 0; y++) {
                    if (inside && y > -3) put(x, y, z, AIR);
                    else if (inside && y == -3) put(x, y, z, Blocks.WATER);
                    else if (x >= 2 && x <= 11 && z >= 4 && z <= 12 || y == 0) {
                        put(x, y, z, y == 0 ? (hash(x, 2, z) < 0.12f ? Blocks.COBBLESTONE : Blocks.SMOOTH_QUARTZ) : Blocks.LIGHT_BLUE_TERRACOTTA);
                    }
                }
            }
        }
        ladder(3, -3, 0, 8, Direction.EAST);
        for (int z : new int[]{5, 9}) {
            put(12, 1, z, Blocks.WHITE_WOOL);
            put(12, 1, z + 1, Blocks.QUARTZ_SLAB);
        }
        put(10, -2, 10, WastelandMaterials.SCRAP_HEAP.get());
        put(10, -3, 10, WastelandMaterials.SCRAP_HEAP.get());
    }

    private void rooms(Block paint) {
        for (int x = LEFT; x <= RIGHT; x++) {
            for (int z = FRONT; z <= BACK; z++) {
                boolean divider = (x - LEFT) % ROOM == 0, outside = z == FRONT || z == BACK || x == LEFT || x == RIGHT;
                put(x, 0, z, Blocks.SPRUCE_PLANKS);
                for (int floor = 0; floor < 2; floor++) {
                    int y0 = floor * STOREY;
                    for (int y = y0 + 1; y < y0 + STOREY; y++) {
                        int inRoom = (x - LEFT) % ROOM;
                        if (z == FRONT && inRoom == 2 && y <= y0 + 2) continue; // door
                        if ((outside || divider) && y > y0 + 1 && isHole(x, y, z, 0.12f)) continue;
                        if (z == FRONT && y == y0 + 2 && inRoom >= 4) {
                            if (hash(x, y, z) < 0.5f) put(x, y, z, Blocks.GLASS_PANE);
                        } else if (outside) {
                            put(x, y, z, divider ? Blocks.WHITE_CONCRETE : paint);
                        } else if (divider) {
                            put(x, y, z, Blocks.WHITE_TERRACOTTA);
                        }
                    }
                }
                // Holes in the floor of the second storey, but not on the way in
                boolean way = z <= FRONT + 2 || (x - LEFT) % ROOM == 2 || (x - LEFT) % ROOM == 3;
                if (outside || divider || way || !isHole(x, STOREY, z, 0.22f)) put(x, STOREY, z, outside ? Blocks.WHITE_CONCRETE : Blocks.SPRUCE_PLANKS);
                if (!isHole(x, STOREY * 2, z, 0.24f)) put(x, STOREY * 2, z, Blocks.SMOOTH_STONE);
            }
        }
        for (int floor = 0; floor < 2; floor++) {
            for (int room = 0; room < ROOMS; room++) room(LEFT + room * ROOM, floor * STOREY, floor, room);
        }
    }

    private void room(int x0, int y0, int floor, int room) {
        int key = floor * ROOMS + room;
        float fate = hash(key, 30, 0);
        if (hash(key, 31, 0) < 0.65f) door(x0 + 2, y0 + 1, FRONT, Blocks.WARPED_DOOR, Direction.SOUTH);
        text(x0 + 3, y0 + 2, FRONT, Direction.NORTH, Component.literal(String.valueOf((floor + 1) * 100 + room + 1)), 1.4f);
        // The furniture stands on floor that is always there
        for (int x = x0 + 1; x < x0 + ROOM; x++) {
            for (int z = BACK - 3; z < BACK; z++) put(x, y0, z, Blocks.SPRUCE_PLANKS);
        }
        bed(x0 + 2, y0 + 1, BACK - 2, Direction.SOUTH, room % 2 == 0 ? Blocks.RED_BED : Blocks.ORANGE_BED);
        put(x0 + 1, y0 + 1, BACK - 1, Blocks.BARREL);
        put(x0 + 4, y0 + 1, BACK - 3, Blocks.CRAFTING_TABLE);
        if (room == 1 || room == 3 || floor == 1 && room == 4) chest(x0 + 4, y0 + 1, BACK - 1, Direction.NORTH, loot("motel"));
        else put(x0 + 4, y0 + 1, BACK - 1, fate < 0.5f ? Blocks.CAULDRON : Blocks.COBWEB);
        // Some guests never checked out
        if (fate < 0.55f) inhabitant(ModEntities.SMART_ZOMBIE.get(), x0 + 2, y0 + 1, FRONT + 2);
        else if (fate < 0.7f) inhabitant(CreatureTypes.RADROACH.get(), x0 + 2, y0 + 1, FRONT + 2);
    }

    // In front of the upper rooms, with stairs up to it at the right end
    private void walkway() {
        int landing = RIGHT - 4;
        for (int x = LEFT; x <= RIGHT; x++) {
            for (int z = 19; z <= 21; z++) {
                if (z == 19 && x > landing) continue;
                put(x, STOREY, z, Blocks.SMOOTH_STONE);
                boolean edge = z == (x > landing ? 20 : 19) && x != landing || x == LEFT || x == RIGHT;
                if (edge && hash(x, 32, z) > 0.12f) put(x, STOREY + 1, z, Blocks.IRON_BARS);
                if (!isHole(x, STOREY * 2, z, 0.3f)) put(x, STOREY * 2, z, Blocks.SMOOTH_STONE_SLAB);
            }
            if ((x - LEFT) % ROOM == 0 && x < landing) {
                for (int y = 1; y < STOREY * 2; y++) if (y != STOREY) put(x, y, 19, Blocks.POLISHED_DEEPSLATE_WALL);
            }
        }
        for (int step = 0; step < STOREY; step++) {
            int x = RIGHT - step;
            for (int y = 1; y <= step; y++) put(x, y, 19, Blocks.SMOOTH_STONE);
            stairs(x, step + 1, 19, Blocks.STONE_BRICK_STAIRS, Direction.WEST);
        }
    }

    private void office(Block paint) {
        for (int x = 2; x < LEFT; x++) {
            for (int z = 20; z <= BACK; z++) {
                boolean wall = x == 2 || z == 20 || z == BACK || x == LEFT - 1;
                put(x, 0, z, (x + z) % 2 == 0 ? Blocks.WHITE_CONCRETE : Blocks.RED_TERRACOTTA);
                for (int y = 1; y <= 3 && wall; y++) {
                    if (z == 20 && x == 6 && y <= 2 || y > 1 && isHole(x, y, z, 0.12f)) continue;
                    boolean window = y == 2 && z == 20 && x != 2 && x != LEFT - 1;
                    if (!window || hash(x, y, z) < 0.6f) put(x, y, z, window ? Blocks.GLASS_PANE : paint);
                }
                if (!isHole(x, 4, z, 0.2f)) put(x, 4, z, Blocks.SMOOTH_STONE);
            }
        }
        for (int x = 3; x <= 6; x++) put(x, 1, 25, Blocks.DARK_OAK_PLANKS);
        put(4, 2, 25, Blocks.LANTERN);
        put(3, 1, 22, Blocks.RED_WOOL);
        put(3, 1, 23, Blocks.RED_WOOL);
        for (int x = 3; x <= 5; x++) put(x, 2, BACK - 1, Blocks.BOOKSHELF);
        for (int x = 3; x <= 5; x++) put(x, 1, BACK - 1, Blocks.BOOKSHELF);
        chest(7, 1, BACK - 1, Direction.NORTH, loot("motel"));
        text(4.5, 3, 20, Direction.NORTH, Component.literal("Office").withStyle(ChatFormatting.BOLD), 2);
    }

    private void sign() {
        for (int x : new int[]{16, 22}) {
            for (int y = 1; y <= 11; y++) put(x, y, 2, Blocks.POLISHED_DEEPSLATE);
        }
        for (int x = 14; x <= 24; x++) {
            for (int y = 7; y <= 10; y++) put(x, y, 2, y == 7 || y == 10 || x == 14 || x == 24 ? Blocks.ORANGE_CONCRETE : Blocks.BLUE_CONCRETE);
        }
        fill(17, 5, 2, 21, 5, 2, Blocks.BLACK_CONCRETE.defaultBlockState());
        Component name = Component.literal(pick(NAMES)).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD)
                .append(Component.literal("\nMOTEL").withStyle(ChatFormatting.WHITE));
        text(19, 8, 2, Direction.NORTH, name, 3.6f);
        text(19, 8, 2, Direction.SOUTH, name, 3.6f);
        text(19, 5, 2, Direction.NORTH, Component.literal("NO VACANCY").withStyle(ChatFormatting.RED), 2.4f);
    }
}
