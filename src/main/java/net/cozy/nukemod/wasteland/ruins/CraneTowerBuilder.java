package net.cozy.nukemod.wasteland.ruins;

import net.cozy.nukemod.creatures.CreatureTypes;
import net.cozy.nukemod.creatures.SentryBotEntity;
import net.cozy.nukemod.labs.LabItems;
import net.cozy.nukemod.labs.Nation;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * The headquarters of the Cranewell company, the only building that the bombs left alone. Six floors tell what
 * happened. On top is the office of its owner, who comes out when both launch keys are turned.
 */
class CraneTowerBuilder extends LandmarkBuilder {

    static final int SIZE = 37;
    static final int DOOR_X = 18, DOOR_Z = 6;
    private static final int LAST = 30;          // the walls are at 6 and 30
    private static final int FLOOR = 6;          // height of each floor
    private static final int TOP = 6;            // the floor of the owner
    private static final int ROOF = TOP * FLOOR + 11;
    static final int HEIGHT = ROOF + 12;

    CraneTowerBuilder(LandmarkPiece piece, WorldGenLevel level, BoundingBox chunk) {
        super(piece, level, chunk);
    }

    @Override
    void build() {
        prepareGround(piece.getBoundingBox());
        plaza();
        shell();
        for (int floor = 0; floor < TOP; floor++) flight(floor);
        lobby(1);
        sales(FLOOR + 1);
        archive(2 * FLOOR + 1);
        launchRoom(3 * FLOOR + 1);
        security(4 * FLOOR + 1);
        treasury(5 * FLOOR + 1);
        office(TOP * FLOOR + 1);
        roof();
        guards();
    }

    private static MutableComponent words(String name, ChatFormatting... style) {
        return Component.translatable("sign.nukemod.crane_" + name).withStyle(style);
    }

    // ---------------------------------------------------------------- outside

    private void plaza() {
        for (int x = 1; x <= 35; x++) {
            for (int z = 1; z <= 35; z++) {
                float roll = hash(x, 5, z);
                put(x, 0, z, roll < 0.1f ? Blocks.CRACKED_STONE_BRICKS : roll < 0.2f ? Blocks.GRAVEL : Math.abs(x - 18) <= 1 && z < 6 ? Blocks.YELLOW_CONCRETE : Blocks.POLISHED_ANDESITE);
            }
        }
        for (int x : new int[]{3, 11, 25, 33}) {
            for (int y = 1; y <= 4; y++) put(x, y, 2, Blocks.POLISHED_BLACKSTONE_WALL);
            put(x, 5, 2, Blocks.SEA_LANTERN);
        }
        car(20, 2, 0, false, Blocks.BLACK_CONCRETE);
    }

    private void shell() {
        for (int x = 6; x <= LAST; x++) {
            for (int z = 6; z <= LAST; z++) {
                boolean edge = x == 6 || x == LAST || z == 6 || z == LAST;
                boolean pillar = edge && (x == 6 || x == LAST ? (z - 6) % 4 == 0 : (x - 6) % 4 == 0);
                for (int y = 0; y <= ROOF; y++) {
                    boolean top = y > TOP * FLOOR;
                    boolean slab = y == ROOF || !top && y % FLOOR == 0;
                    Block block;
                    if (edge) block = pillar ? Blocks.BLACK_CONCRETE : slab ? Blocks.YELLOW_CONCRETE : !top && y % FLOOR == 1 ? Blocks.POLISHED_BLACKSTONE : Blocks.GRAY_STAINED_GLASS;
                    else if (slab) block = isLamp(x, z) && y > 0 ? Blocks.SEA_LANTERN : y == TOP * FLOOR ? (x + z) % 2 == 0 ? Blocks.POLISHED_BLACKSTONE : Blocks.SMOOTH_QUARTZ : Blocks.POLISHED_DEEPSLATE;
                    else block = Blocks.AIR;
                    put(x, y, z, block);
                }
            }
        }
        // The stairs have a room of their own on each floor
        for (int floor = 0; floor <= TOP; floor++) {
            for (int y = floor * FLOOR + 1; y < (floor == TOP ? ROOF : (floor + 1) * FLOOR); y++) {
                boolean opening = y <= floor * FLOOR + 3;
                for (int x = 7; x <= 18; x++) put(x, y, 23, opening && (x == 8 || x == 9 || x == 16 || x == 17) ? Blocks.AIR : Blocks.BLACK_CONCRETE);
                for (int z = 24; z < LAST; z++) put(18, y, z, Blocks.BLACK_CONCRETE);
            }
        }
        fill(17, 1, 6, 19, 4, 6, AIR); // the front door is long gone
    }

    private static boolean isLamp(int x, int z) {
        return x % 5 == 3 && z % 5 == 4;
    }

    // Up along one side and back along the other, so that they lie above each other
    private void flight(int floor) {
        boolean even = floor % 2 == 0;
        int z = even ? 28 : 25, y = floor * FLOOR + 1;
        for (int step = 0; step < FLOOR; step++) {
            int x = even ? 10 + step : 15 - step;
            for (int side = z; side <= z + 1; side++) {
                put(x, (floor + 1) * FLOOR, side, AIR);
                for (int below = y; below < y + step; below++) put(x, below, side, Blocks.POLISHED_BLACKSTONE);
                stairs(x, y + step, side, Blocks.POLISHED_BLACKSTONE_STAIRS, even ? Direction.EAST : Direction.WEST);
            }
        }
        text(even ? 16.5 : 8.5, y + 3, 23, Direction.NORTH, Component.literal("\u2191 " + (floor + 1)).withStyle(ChatFormatting.GOLD), 1.5f);
    }

    private void roof() {
        for (int x = 6; x <= LAST; x++) for (int z = 6; z <= LAST; z++) if (x == 6 || x == LAST || z == 6 || z == LAST) put(x, ROOF + 1, z, Blocks.YELLOW_CONCRETE);
        // A crane, of course
        for (int y = 1; y <= 9; y++) put(18, ROOF + y, 18, y % 2 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE);
        for (int x = 11; x <= 31; x++) put(x, ROOF + 10, 18, x % 2 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE);
        put(18, ROOF + 11, 18, Blocks.REDSTONE_BLOCK);
        for (int y = 5; y <= 9; y++) put(30, ROOF + y, 18, Blocks.CHAIN);
        put(30, ROOF + 4, 18, Blocks.GOLD_BLOCK);
        int y = TOP * FLOOR;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int x = side == Direction.EAST ? LAST : side == Direction.WEST ? 6 : 18, z = side == Direction.SOUTH ? LAST : side == Direction.NORTH ? 6 : 18;
            text(x, y - 1, z, side, words("name", ChatFormatting.GOLD, ChatFormatting.BOLD), 11);
        }
        text(18, 5, 6, Direction.NORTH, words("name", ChatFormatting.GOLD, ChatFormatting.BOLD), 3);
    }

    // ---------------------------------------------------------------- floors, y is one above the floor

    private void desk(int x, int y, int z) {
        for (int i = 0; i < 3; i++) put(x + i, y, z, Blocks.DARK_OAK_PLANKS);
        put(x, y + 1, z, Blocks.LANTERN);
        stairs(x + 1, y, z + 1, Blocks.DARK_OAK_STAIRS, Direction.SOUTH);
    }

    private void lobby(int y) {
        for (int z = 7; z <= 22; z++) for (int x = 17; x <= 19; x++) put(x, 0, z, Blocks.YELLOW_CONCRETE);
        for (int x = 15; x <= 21; x++) put(x, y, 18, x % 2 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE);
        for (int x : new int[]{10, 26}) for (int z : new int[]{10, 16}) for (int dy = 0; dy < 5; dy++) put(x, y + dy, z, dy == 2 ? Blocks.SEA_LANTERN : Blocks.SMOOTH_QUARTZ);
        text(13, y + 2, 23, Direction.NORTH, words("name", ChatFormatting.GOLD, ChatFormatting.BOLD), 3);
        text(12.5, y + 1, 23, Direction.NORTH, words("motto", ChatFormatting.WHITE), 1.1f);
        openBook(23, y, 18, Direction.NORTH, "cranewell_1");
    }

    // Model homes for the end of the world
    private void sales(int y) {
        text(12.5, y + 3, 23, Direction.NORTH, words("sales", ChatFormatting.GOLD), 1.8f);
        for (int x : new int[]{8, 23}) {
            for (int dx = 0; dx <= 5; dx++) {
                for (int dz = 0; dz <= 4; dz++) {
                    boolean wall = dx == 0 || dx == 5 || dz == 0;
                    put(x + dx, y - 1, 8 + dz, Blocks.SMOOTH_STONE);
                    for (int dy = 0; dy < 3; dy++) if (wall) put(x + dx, y + dy, 8 + dz, Blocks.LIGHT_GRAY_CONCRETE);
                }
            }
            bed(x + 1, y, 10, Direction.NORTH, Blocks.YELLOW_BED);
            put(x + 4, y, 9, Blocks.BARREL);
            put(x + 3, y, 9, Blocks.CRAFTING_TABLE);
        }
        desk(16, y, 15);
        desk(24, y, 18);
        chest(28, y, 27, Direction.WEST, loot("crane_office"));
    }

    private void archive(int y) {
        text(12.5, y + 3, 23, Direction.NORTH, words("archive", ChatFormatting.GOLD), 1.8f);
        for (int z = 9; z <= 18; z += 3) {
            for (int x = 9; x <= 27; x++) {
                if (x >= 16 && x <= 20) continue;
                for (int dy = 0; dy < 3; dy++) put(x, y + dy, z, hash(x, y + dy, z) < 0.85f ? Blocks.BOOKSHELF : Blocks.COBWEB);
            }
        }
        openBook(18, y, 8, Direction.SOUTH, "cranewell_2");
        chest(28, y, 28, Direction.WEST, loot("crane_office"));
    }

    // From here he fired at both countries at once
    private void launchRoom(int y) {
        for (int x = 9; x <= 27; x++) for (int dy = 1; dy <= 3; dy++) put(x, y + dy, 7, x % 6 == 0 || dy == 3 ? Blocks.BLACK_CONCRETE : hash(x, y + dy, 7) < 0.3f ? Blocks.REDSTONE_BLOCK : Blocks.GREEN_TERRACOTTA);
        for (int x = 10; x <= 26; x++) {
            if (x == 18) continue;
            put(x, y, 11, x % 3 == 0 ? Blocks.CHISELED_STONE_BRICKS : Blocks.SMOOTH_STONE);
            if (x % 3 == 0) stairs(x, y, 12, Blocks.POLISHED_ANDESITE_STAIRS, Direction.SOUTH);
        }
        openBook(18, y, 11, Direction.SOUTH, "cranewell_3");
        text(18, y + 4, 7, Direction.SOUTH, Component.literal("06:12").withStyle(ChatFormatting.RED, ChatFormatting.BOLD), 3);
        text(12.5, y + 3, 23, Direction.NORTH, words("launch", ChatFormatting.RED), 1.8f);
    }

    private void security(int y) {
        text(12.5, y + 3, 23, Direction.NORTH, words("security", ChatFormatting.GOLD), 1.8f);
        for (int x = 8; x <= 28; x += 4) {
            put(x, y, 8, Blocks.SMITHING_TABLE);
            put(x + 1, y + 1, 7, Blocks.TARGET);
        }
        for (int x : new int[]{12, 24}) for (int z = 11; z <= 17; z++) if (z != 14) for (int dy = 0; dy < 2; dy++) put(x, y + dy, z, Blocks.IRON_BARS);
        chest(28, y, 26, Direction.WEST, loot("crane_security"));
    }

    private void treasury(int y) {
        text(12.5, y + 3, 23, Direction.NORTH, words("treasury", ChatFormatting.GOLD), 1.8f);
        for (int x = 10; x <= 26; x++) {
            for (int z = 9; z <= 17; z++) {
                boolean edge = x == 10 || x == 26 || z == 9 || z == 17;
                if (edge && !(z == 17 && Math.abs(x - 18) <= 1)) for (int dy = 0; dy < 5; dy++) put(x, y + dy, z, Blocks.IRON_BARS);
            }
        }
        for (int[] at : new int[][]{{12, 11}, {13, 11}, {24, 11}, {12, 15}, {24, 15}, {24, 14}}) put(at[0], y, at[1], Blocks.GOLD_BLOCK);
        put(12, y + 1, 11, Blocks.GOLD_BLOCK);
        chest(16, y, 11, Direction.SOUTH, loot("crane_treasury"));
        chest(20, y, 11, Direction.SOUTH, loot("crane_treasury"));
        chest(28, y, 26, Direction.WEST, loot("crane_office"));
    }

    // Room for a fight. The two key switches are on the desk, see KeySwitchBlock.
    private void office(int y) {
        for (int x : new int[]{10, 26}) for (int z : new int[]{10, 18}) for (int dy = 0; dy < 10; dy++) put(x, y + dy, z, dy % 4 == 3 ? Blocks.SEA_LANTERN : dy % 4 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE);
        for (int x = 16; x <= 20; x++) put(x, y, 12, Blocks.DARK_OAK_PLANKS);
        put(17, y, 12, LabItems.AURELIAN_SWITCH.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
        put(19, y, 12, LabItems.KORVATHI_SWITCH.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
        put(16, y + 1, 12, Blocks.LANTERN);
        put(20, y + 1, 12, Blocks.LANTERN);
        // His throne
        for (int x = 17; x <= 19; x++) for (int dy = 0; dy < (x == 18 ? 4 : 2); dy++) put(x, y + dy, 7, x == 18 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE);
        stairs(18, y, 8, Blocks.QUARTZ_STAIRS, Direction.NORTH);
        openBook(22, y, 25, Direction.WEST, "cranewell_4");
        bed(27, y, 27, Direction.EAST, Blocks.YELLOW_BED);
        chest(28, y, 25, Direction.WEST, loot("crane_treasury"));
        text(12.5, y + 5, 23, Direction.NORTH, words("ruler", ChatFormatting.GOLD, ChatFormatting.BOLD), 2.2f);
    }

    private void guards() {
        for (int[] at : new int[][]{{13, 0, 13}, {23, 0, 13}, {18, 1, 19}, {12, 2, 20}, {18, 3, 15}, {25, 3, 19}, {18, 4, 14}, {9, 4, 14}, {27, 4, 14}, {18, 5, 20}, {25, 5, 20}}) {
            inhabitant(CreatureTypes.SENTRY_BOT.get(), at[0], at[1] * FLOOR + 1, at[2], (SentryBotEntity bot) -> bot.setNation(Nation.CRANEWELL));
        }
    }
}
