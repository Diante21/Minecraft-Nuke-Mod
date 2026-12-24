package net.cozy.nukemod.wasteland.ruins;

import net.cozy.nukemod.wasteland.plants.WastelandPlants;
import net.cozy.nukemod.materials.WastelandMaterials;
import net.cozy.nukemod.settlers.Survivor;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * A small town behind a wall of scrap. The gate is in the front, a street runs from there past the
 * market stalls to the back, and everything is lit so that nothing hostile appears inside.
 */
class SettlementBuilder extends LandmarkBuilder {

    static final int GATE = 21;                 // the gate and the street are 4 wide, from one less than this
    private static final int WALL = 4;          // height
    private static final int TOWER = 6;         // height of the platforms in the corners

    private static final String[] NAMES = {"New Hope", "Haven", "Last Stop", "Fort Mercy", "Rustwall", "Sanctuary", "Lantern Hill",
            "Second Chance", "Camp Liberty", "Tin Town", "Safe Harbor", "Dustbowl", "Freeside", "Junction", "Fort Patch", "Clearwater"};

    SettlementBuilder(LandmarkPiece piece, WorldGenLevel level, BoundingBox chunk) {
        super(piece, level, chunk);
    }

    static String name(long seed) {
        return NAMES[RandomSource.create(seed ^ 0x5E771E).nextInt(NAMES.length)];
    }

    @Override
    void build() {
        prepareGround(piece.getBoundingBox());
        ground();
        wall();
        gate();
        for (int x : new int[]{2, size - 7}) {
            for (int z : new int[]{2, size - 7}) guardTower(x, z);
        }
        square();

        stall(true, 9, "Arms", Survivor.Role.ARMS_DEALER, Blocks.RED_WOOL);
        stall(false, 9, "Food", Survivor.Role.COOK, Blocks.YELLOW_WOOL);
        stall(true, 28, "Medicine", Survivor.Role.DOCTOR, Blocks.WHITE_WOOL);
        stall(false, 28, "Scrap", Survivor.Role.SCAVENGER, Blocks.GRAY_WOOL);

        shack(3, 14, true);
        shack(3, 24, true);
        shack(34, 14, false);
        shack(34, 24, false);
        bunkhouse();
        greenhouse();
        waterTower();
        car(5, 8, 0, false, pick(CAR_COLORS));
        put(5, 1, 12, WastelandMaterials.SCRAP_HEAP.get());

        for (int[] at : new int[][]{{17, 17}, {26, 18}, {18, 26}, {24, 25}}) resident(Survivor.Role.SETTLER, at[0], 1, at[1], 11);
    }

    // ---------------------------------------------------------------- ground and wall

    // Nothing that dead trees grow on
    private void ground() {
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                boolean street = x >= GATE - 1 && x <= GATE + 2;
                float roll = hash(x, 1, z);
                Block block = street ? (roll < 0.7f ? Blocks.GRAVEL : Blocks.COBBLESTONE)
                        : smooth(x, 1, z, 5) < 0.6f ? Blocks.PACKED_MUD : roll < 0.7f ? Blocks.GRAVEL : Blocks.PACKED_MUD;
                put(x, 0, z, block);
                put(x, -1, z, Blocks.DIRT); // gravel falls
            }
        }
        for (int[] at : new int[][]{{19, 6}, {24, 6}, {19, 14}, {24, 14}, {19, 29}, {24, 29}, {19, 38}, {24, 38}, {11, 6}, {32, 6}, {11, 22}, {32, 22}, {4, 22}, {39, 22}, {4, 33}, {39, 33}, {3, 10}, {40, 10}}) lamp(at[0], at[1]);
    }

    private void lamp(int x, int z) {
        for (int y = 1; y <= 3; y++) put(x, y, z, Blocks.SPRUCE_FENCE);
        put(x, 4, z, Blocks.LANTERN);
    }

    // Sheets of whatever was lying around, between posts
    private void wall() {
        for (int i = 1; i < size - 1; i++) {
            wallColumn(i, 1, i);
            wallColumn(i, size - 2, i + 50);
            wallColumn(1, i, i + 100);
            wallColumn(size - 2, i, i + 150);
        }
    }

    private void wallColumn(int x, int z, int along) {
        if (z == 1 && x >= GATE - 1 && x <= GATE + 2) return;
        boolean post = along % 5 == 1;
        float sheet = hash(along / 5, 3, 0);
        Block block = post ? Blocks.STRIPPED_SPRUCE_LOG : sheet < 0.3f ? Blocks.WEATHERED_CUT_COPPER : sheet < 0.55f ? Blocks.SPRUCE_PLANKS
                : sheet < 0.75f ? Blocks.BRICKS : Blocks.LIGHT_GRAY_TERRACOTTA;
        for (int y = 1; y <= WALL + (post ? 1 : 0); y++) {
            put(x, y, z, !post && hash(x, y + 4, z) < 0.12f ? WastelandMaterials.SCRAP_HEAP.get() : block);
        }
        if (!post) put(x, WALL + 1, z, Blocks.IRON_BARS); // too high and too thin to climb over
    }

    private void gate() {
        for (int x : new int[]{GATE - 2, GATE + 3}) {
            for (int y = 1; y <= 7; y++) {
                put(x, y, 1, Blocks.STRIPPED_SPRUCE_LOG);
                put(x, y, 0, y == 7 ? Blocks.LANTERN : Blocks.STRIPPED_SPRUCE_LOG);
            }
        }
        fill(GATE - 2, 5, 0, GATE + 3, 6, 1, Blocks.DARK_OAK_PLANKS.defaultBlockState());
        text(GATE + 0.5, 5, 0, Direction.NORTH, Component.literal(name(piece.seed)).withStyle(ChatFormatting.BOLD).append("\nTrading Post"), 2.6f);
        text(GATE + 0.5, 5, 1, Direction.SOUTH, Component.literal("Safe travels"), 2.2f);
        resident(Survivor.Role.GUARD, GATE - 3, 1, 3, 2);
        resident(Survivor.Role.GUARD, GATE + 4, 1, 3, 2);
    }

    private void guardTower(int x0, int z0) {
        for (int x : new int[]{x0, x0 + 4}) {
            for (int z : new int[]{z0, z0 + 4}) {
                for (int y = 1; y <= TOWER + 3; y++) put(x, y, z, Blocks.SPRUCE_LOG);
            }
        }
        int ladderX = x0 < size / 2 ? x0 + 4 : x0; // on the side that faces the town
        for (int x = x0; x <= x0 + 4; x++) {
            for (int z = z0; z <= z0 + 4; z++) {
                boolean edge = x == x0 || x == x0 + 4 || z == z0 || z == z0 + 4;
                boolean corner = (x == x0 || x == x0 + 4) && (z == z0 || z == z0 + 4);
                boolean entry = x == ladderX && z == z0 + 2;
                if (!corner) put(x, TOWER, z, Blocks.SPRUCE_PLANKS);
                if (edge && !corner && !entry) put(x, TOWER + 1, z, hash(x, 7, z) < 0.5f ? Blocks.SPRUCE_SLAB : Blocks.IRON_TRAPDOOR);
                put(x, TOWER + 4, z, Blocks.WEATHERED_CUT_COPPER_SLAB);
            }
        }
        boolean left = x0 < size / 2;
        for (int y = 1; y < TOWER; y++) put(ladderX, y, z0 + 2, Blocks.SPRUCE_LOG);
        ladder(ladderX + (left ? 1 : -1), 1, TOWER, z0 + 2, left ? Direction.EAST : Direction.WEST);
        put(x0 + 2, TOWER + 3, z0 + 2, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        resident(Survivor.Role.GUARD, x0 + 2, TOWER + 1, z0 + 2, 1);
    }

    // ---------------------------------------------------------------- the middle of town

    // A fire that never goes out. Its smoke shows from far away.
    private void square() {
        for (int x = 15; x <= 28; x++) {
            for (int z = 17; z <= 26; z++) {
                if (hash(x, 9, z) < 0.75f) put(x, 0, z, worn(Blocks.SMOOTH_STONE, x, 0, z));
            }
        }
        put(GATE, 0, 21, Blocks.HAY_BLOCK);
        put(GATE, 1, 21, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.SIGNAL_FIRE, true));
        for (int[] at : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) put(GATE + at[0], 0, 21 + at[1], Blocks.COBBLESTONE);
        for (int offset = -1; offset <= 1; offset++) {
            stairs(GATE + offset, 1, 18, Blocks.SPRUCE_STAIRS, Direction.NORTH);
            stairs(GATE + offset, 1, 24, Blocks.SPRUCE_STAIRS, Direction.SOUTH);
        }
        put(16, 1, 19, Blocks.CRAFTING_TABLE);
        put(16, 1, 20, Blocks.BARREL);
        put(28, 1, 20, Blocks.CAULDRON);
    }

    /** Seven long and five deep, with the counter at the street. */
    private void stall(boolean left, int z0, String sign, Survivor.Role trader, Block cloth) {
        int back = left ? 12 : 31, front = left ? 17 : 26, step = left ? 1 : -1;
        for (int i = 0; i <= 5; i++) {
            int x = back + i * step;
            for (int z = z0; z <= z0 + 6; z++) {
                put(x, 0, z, Blocks.SPRUCE_PLANKS);
                boolean side = z == z0 || z == z0 + 6;
                boolean door = i == 1 && z == z0 + 6;
                if (i == 0 || side && i < 5) {
                    for (int y = 1; y <= 3; y++) if (!door || y == 3) put(x, y, z, side && i == 0 ? Blocks.SPRUCE_LOG : Blocks.SPRUCE_PLANKS);
                }
                if (i == 5) {
                    if (side) for (int y = 1; y <= 3; y++) put(x, y, z, Blocks.SPRUCE_LOG);
                    else put(x, 1, z, Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
                    put(x, 4, z, Blocks.DARK_OAK_PLANKS);
                } else {
                    put(x, 4, z, (z - z0) % 2 == 0 ? cloth : Blocks.LIGHT_GRAY_WOOL);
                }
            }
        }
        text(front, 4, z0 + 3, left ? Direction.EAST : Direction.WEST, Component.literal(sign).withStyle(ChatFormatting.BOLD), 3.2f);
        put(back + 2 * step, 3, z0 + 3, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));

        // Goods along the back wall
        Block[] goods = switch (trader) {
            case ARMS_DEALER -> new Block[]{Blocks.ANVIL, Blocks.GRINDSTONE, Blocks.FLETCHING_TABLE, Blocks.TARGET, Blocks.BARREL};
            case COOK -> new Block[]{Blocks.SMOKER, Blocks.BARREL, Blocks.HAY_BLOCK, Blocks.PUMPKIN, Blocks.COMPOSTER};
            case DOCTOR -> new Block[]{Blocks.BREWING_STAND, Blocks.CAULDRON, Blocks.BOOKSHELF, Blocks.BARREL, Blocks.BOOKSHELF};
            default -> new Block[]{WastelandMaterials.SCRAP_HEAP.get(), Blocks.BARREL, Blocks.STONECUTTER, WastelandMaterials.SCRAP_HEAP.get(), Blocks.BLAST_FURNACE};
        };
        for (int i = 0; i < goods.length; i++) {
            BlockState state = goods[i].defaultBlockState();
            if (state.hasProperty(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING) && goods[i] != Blocks.ANVIL) {
                state = state.setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, left ? Direction.EAST : Direction.WEST);
            }
            put(back + step, 1, z0 + 1 + i, state);
        }
        // The way in is at the end, so nothing may stand there
        put(back + step, 1, z0 + 5, AIR);
        resident(trader, back + 3 * step, 1, z0 + 3, 1);
    }

    // ---------------------------------------------------------------- homes

    private void shack(int x0, int z0, boolean left) {
        Block wall = pick(new Block[]{Blocks.SPRUCE_PLANKS, Blocks.BROWN_TERRACOTTA, Blocks.LIGHT_GRAY_TERRACOTTA, Blocks.MUD_BRICKS});
        room(x0, z0, x0 + 6, z0 + 6, wall, 3);
        int doorX = left ? x0 + 6 : x0;
        door(doorX, 1, z0 + 3, Blocks.SPRUCE_DOOR, left ? Direction.WEST : Direction.EAST);
        int far = left ? x0 + 1 : x0 + 5;
        bed(far, 1, z0 + 1, Direction.SOUTH, pick(new Block[]{Blocks.GREEN_BED, Blocks.BROWN_BED, Blocks.GRAY_BED}));
        put(far, 1, z0 + 5, Blocks.BARREL);
        put(far + (left ? 1 : -1), 1, z0 + 5, Blocks.FURNACE);
        put(far, 2, z0 + 5, Blocks.LANTERN);
        for (int z : new int[]{z0, z0 + 6}) put(x0 + 3, 2, z, Blocks.GLASS_PANE);
    }

    // Free beds for travelers
    private void bunkhouse() {
        room(9, 36, 18, 41, Blocks.BRICKS, 3);
        door(14, 1, 36, Blocks.SPRUCE_DOOR, Direction.SOUTH);
        for (int x : new int[]{10, 12, 14, 16}) bed(x, 1, 39, Direction.SOUTH, Blocks.BLUE_BED);
        put(17, 1, 37, Blocks.LANTERN);
        put(10, 1, 37, Blocks.LANTERN);
        put(17, 1, 40, Blocks.BARREL);
        for (int x : new int[]{11, 17}) put(x, 2, 36, Blocks.GLASS_PANE);
        text(14, 3, 36, Direction.NORTH, Component.literal("Bunkhouse"), 2.4f);
    }

    private void room(int x0, int z0, int x1, int z1, Block wall, int height) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean edgeX = x == x0 || x == x1, edgeZ = z == z0 || z == z1;
                put(x, 0, z, Blocks.SPRUCE_PLANKS);
                for (int y = 1; y <= height; y++) {
                    if (edgeX && edgeZ) put(x, y, z, Blocks.STRIPPED_DARK_OAK_LOG);
                    else if (edgeX || edgeZ) put(x, y, z, hash(x, y, z) < 0.07f ? Blocks.WEATHERED_CUT_COPPER : wall);
                }
                put(x, height + 1, z, hash(x, 11, z) < 0.8f ? Blocks.WEATHERED_CUT_COPPER : Blocks.SPRUCE_PLANKS);
            }
        }
    }

    // Clean soil under glass
    private void greenhouse() {
        for (int x = 25; x <= 35; x++) {
            for (int z = 36; z <= 41; z++) {
                boolean edgeX = x == 25 || x == 35, edgeZ = z == 36 || z == 41;
                boolean entry = x == 25 && z == 38;
                if (edgeX || edgeZ) {
                    put(x, 1, z, Blocks.SPRUCE_PLANKS);
                    for (int y = 2; y <= 3; y++) put(x, y, z, edgeX && edgeZ ? Blocks.STRIPPED_SPRUCE_LOG : Blocks.GLASS);
                    if (entry) door(x, 1, z, Blocks.SPRUCE_DOOR, Direction.EAST);
                } else if (z == 38) {
                    put(x, 0, z, x % 3 == 0 ? Blocks.WATER : Blocks.SPRUCE_PLANKS);
                    if (x % 3 == 0) put(x, -1, z, Blocks.STONE);
                } else {
                    put(x, 0, z, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
                    int age = 3 + (int) (hash(x, 12, z) * 5);
                    put(x, 1, z, (z < 38 ? WastelandPlants.TATO_CROP.get() : z == 39 ? WastelandPlants.RAZORGRAIN_CROP.get() : Blocks.WHEAT).defaultBlockState().setValue(CropBlock.AGE, age));
                }
                put(x, 4, z, (x - 25) % 5 == 0 ? Blocks.SPRUCE_PLANKS : Blocks.GLASS);
            }
        }
        put(30, 3, 38, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    // The town's name is on the tank, where it can be read over the wall
    private void waterTower() {
        int x0 = 33, z0 = 7;
        for (int x : new int[]{x0, x0 + 4}) {
            for (int z : new int[]{z0, z0 + 4}) {
                for (int y = 1; y <= 8; y++) put(x, y, z, Blocks.STRIPPED_DARK_OAK_LOG);
            }
        }
        for (int x = x0; x <= x0 + 4; x++) {
            for (int z = z0; z <= z0 + 4; z++) {
                boolean corner = (x == x0 || x == x0 + 4) && (z == z0 || z == z0 + 4);
                put(x, 9, z, Blocks.DARK_OAK_PLANKS);
                for (int y = 10; y <= 13; y++) put(x, y, z, corner ? Blocks.STRIPPED_DARK_OAK_LOG : Blocks.WEATHERED_COPPER);
                put(x, 14, z, Blocks.DARK_OAK_SLAB);
            }
        }
        put(x0 + 2, 15, z0 + 2, Blocks.LANTERN);
        String name = name(piece.seed);
        text(x0 + 2, 11, z0, Direction.NORTH, Component.literal(name.replace(" ", "\n")).withStyle(ChatFormatting.BOLD), Math.min(3.2f, 26f / name.length()));
    }
}
