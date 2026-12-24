package net.cozy.nukemod.wasteland.ruins;

import net.cozy.nukemod.creatures.CreatureTypes;
import net.cozy.nukemod.creatures.SewerGatorEntity;
import net.cozy.nukemod.materials.WastelandMaterials;
import net.cozy.nukemod.settlers.Survivor;
import net.cozy.nukemod.wasteland.caves.GlowThreadsBlock;
import net.cozy.nukemod.wasteland.caves.IrradiatedCaves;
import net.cozy.nukemod.wasteland.plants.WastelandPlants;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Draws one {@link SewerPiece}: a channel with a walkway on both sides, under a low arch. */
class SewerBuilder extends StructureCanvas {

    private static final int BED = -10, WALKWAY = -9, FLOOR = -8, CEILING = -4; // you stand in FLOOR
    static final int METRO_FLOOR = -18;
    private static final int METRO_CEILING = -13;
    private static final int LAST = RuinsStructure.LOT - 1;
    private static final int MIDDLE = RuinsStructure.ROAD / 2;
    private static final int MANHOLE_Z = 3, METRO_LADDER_Z = 18;
    private static final int POOL_BED = -12, CISTERN_CEILING = -3;

    private static final Block[] RUBBLE = {Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.CRACKED_STONE_BRICKS, Blocks.COARSE_DIRT};
    private static final String[] GRAFFITI = {"THEY HEAR YOU", "STAY OUT OF THE WATER", "TURN BACK", "SOMETHING LIVES HERE", "WE WERE HERE", "DON'T RUN"};

    private final SewerPiece piece;
    private final RandomSource random; // gives the same numbers in every chunk

    SewerBuilder(SewerPiece piece, WorldGenLevel level, BoundingBox chunk) {
        super(level, chunk, piece.seed, piece.rotation());
        this.piece = piece;
        this.random = RandomSource.create(piece.seed);
    }

    @Override
    BlockPos world(int x, int y, int z) {
        return piece.world(x, y, z);
    }

    void build() {
        switch (piece.kind) {
            case TUNNEL -> tunnel();
            case CROSSING -> crossing();
            case CISTERN -> cistern();
        }
    }

    // ---------------------------------------------------------------- tunnels

    private void tunnel() {
        for (int z = 0; z <= LAST; z++) {
            boolean rib = z % 7 == 3;
            for (int x = -1; x <= 7; x++) {
                boolean wall = x == -1 || x == 7;
                column(x, z, wall, x >= 2 && x <= 4);
                if (wall && rib) for (int y = WALKWAY; y < CEILING; y++) put(x, y, z, Blocks.DEEPSLATE_BRICKS);
                if (!wall && rib) put(x, CEILING - 1, z, Blocks.DEEPSLATE_BRICKS);
                if (!rib && (x == 0 || x == 6)) arch(x, z);
                if (!wall && !rib) growth(x, z);
            }
            put(0, CEILING - 2, z, z % 7 == 6 ? Blocks.WAXED_OXIDIZED_COPPER.defaultBlockState()
                    : Blocks.POLISHED_BASALT.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        }
        for (int z : new int[]{5, 16}) put(7, CEILING - 2, z, hash(7, 1, z) < 0.35f ? Blocks.SEA_LANTERN : Blocks.REDSTONE_LAMP);
        bridge(8, 2);

        int event = random.nextInt(100);
        String graffiti = GRAFFITI[random.nextInt(GRAFFITI.length)];
        boolean cache = random.nextFloat() < 0.3f, written = random.nextFloat() < 0.3f;
        boolean quiet = piece.room() != SewerPiece.Room.NONE || piece.has(SewerPiece.CISTERN_DOOR);
        if (quiet) {
            // What lives in the room is enough
        } else if (event < 20) {
            caveIn();
        } else if (event < 38) {
            for (int i = 0; i < 12; i++) web(random.nextInt(7), CEILING - 1 - random.nextInt(2), 4 + random.nextInt(13));
            crowd(CreatureTypes.RADROACH.get(), new int[][]{{1, 7}, {5, 10}, {6, 14}, {1, 12}});
        } else if (event < 58) {
            crowd(CreatureTypes.CAVE_GHOUL.get(), new int[][]{{1, 8}, {5, 13}});
        } else if (event < 72) {
            crowd(CreatureTypes.MOLE_RAT.get(), new int[][]{{1, 7}, {5, 9}, {5, 13}});
        } else if (event < 80) {
            crowd(CreatureTypes.SEWER_GATOR.get(), new int[][]{{MIDDLE, 14}});
        }
        if (cache) chest(6, FLOOR, 18, Direction.WEST, loot("sewer_cache"));
        if (written) text(-1, CEILING - 3, 11, Direction.EAST, Component.literal(graffiti).withStyle(ChatFormatting.DARK_RED), 1.6f);
        if (piece.has(SewerPiece.MANHOLE)) manhole();
        if (piece.has(SewerPiece.METRO_LADDER)) metroLadder();
        if (piece.room() != SewerPiece.Room.NONE) room();
    }

    // Solid all around, so no cave, water or lava gets in
    private void column(int x, int z, boolean wall, boolean channel) {
        put(x, BED, z, Blocks.DEEPSLATE_BRICKS);
        for (int y = WALKWAY; y < CEILING; y++) {
            if (wall) put(x, y, z, brick(x, y, z));
            else if (y > WALKWAY) put(x, y, z, AIR);
            else if (channel) put(x, y, z, Blocks.WATER);
            else put(x, y, z, hash(x, 2, z) < 0.1f ? Blocks.MUD.defaultBlockState() : brick(x, y, z));
        }
        put(x, CEILING, z, brick(x, CEILING, z));
    }

    private BlockState brick(int x, int y, int z) {
        float damp = smooth(x, y, z, 5), roll = hash(x, y, z);
        if (roll < 0.08f) return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        return (damp + roll * 0.3f > 0.65f ? Blocks.MOSSY_STONE_BRICKS : Blocks.STONE_BRICKS).defaultBlockState();
    }

    private void arch(int x, int z) {
        put(x, CEILING - 1, z, Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.HALF, Half.TOP)
                .setValue(StairBlock.FACING, x == 0 ? Direction.WEST : Direction.EAST));
    }

    private void growth(int x, int z) {
        boolean channel = x >= 2 && x <= 4;
        if (!channel && hash(x, 3, z) < 0.05f) put(x, FLOOR, z, WastelandPlants.GLOWING_MUSHROOM.get());
        if (channel && hash(x, 4, z) < 0.07f) threads(x, CEILING - 1, z);
    }

    private void threads(int x, int y, int z) {
        put(x, y, z, IrradiatedCaves.GLOW_THREADS.get().defaultBlockState().setValue(GlowThreadsBlock.TIP, true));
    }

    private void web(int x, int y, int z) {
        put(x, y, z, Blocks.COBWEB);
    }

    // Lets the sludge pass below it
    private void bridge(int z0, int width) {
        for (int z = z0; z < z0 + width; z++) for (int x = 2; x <= 4; x++) put(x, WALKWAY, z, flat());
    }

    private static BlockState flat() {
        return Blocks.STONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP).setValue(SlabBlock.WATERLOGGED, true);
    }

    // There is always room to get past on one side
    private void caveIn() {
        for (int x = 2; x <= 6; x++) {
            for (int z = 5; z <= 16; z++) {
                double away = Math.hypot((x - 6) / 1.2, (z - 10.5) / 1.8);
                int height = (int) Math.round(4.5 - away * 1.3 + smooth(x, 5, z, 3) * 1.4);
                if (height < 0) continue;
                for (int y = WALKWAY; y < Math.min(CEILING, FLOOR + height); y++) put(x, y, z, RUBBLE[(int) (hash(x, y, z) * RUBBLE.length)]);
            }
        }
    }

    private void crowd(EntityType<? extends Mob> type, int[][] places) {
        for (int[] at : places) {
            put(at[0], FLOOR, at[1], AIR);
            inhabitant(type, at[0], FLOOR, at[1]);
        }
    }

    // ---------------------------------------------------------------- ways in and out

    private void manhole() {
        for (int x = -1; x <= 1; x++) {
            for (int z = MANHOLE_Z - 1; z <= MANHOLE_Z + 1; z++) {
                for (int y = CEILING; y < 0; y++) put(x, y, z, Blocks.STONE_BRICKS);
                if (x >= 0) put(x, 0, z, Blocks.POLISHED_DEEPSLATE);
            }
        }
        for (int y = FLOOR; y <= FLOOR + 1; y++) put(-1, y, MANHOLE_Z, Blocks.STONE_BRICKS);
        fill(0, 1, 1, 0, 3, MANHOLE_Z + 1, AIR);
        ladder(0, FLOOR, -1, MANHOLE_Z, Direction.EAST);
        put(0, 0, MANHOLE_Z, Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.FACING, Direction.EAST).setValue(TrapDoorBlock.OPEN, true));
        put(0, 0, 1, Blocks.POLISHED_DEEPSLATE);
        put(0, 1, 1, Blocks.POLISHED_DEEPSLATE_WALL);
        put(0, 2, 1, Blocks.YELLOW_CONCRETE);
        text(0, 2, 1, Direction.EAST, Component.literal("SEWER").withStyle(ChatFormatting.BLACK, ChatFormatting.BOLD), 1);
        put(0, FLOOR, MANHOLE_Z + 1, AIR);
        put(0, FLOOR, MANHOLE_Z - 1, AIR);
        text(-1, FLOOR + 1, MANHOLE_Z + 1, Direction.EAST, Component.literal("EXIT").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD), 1);
    }

    private void metroLadder() {
        for (int x = -1; x <= 1; x++) {
            for (int z = METRO_LADDER_Z - 1; z <= METRO_LADDER_Z + 1; z++) {
                for (int y = METRO_CEILING + 1; y <= BED; y++) put(x, y, z, Blocks.STONE_BRICKS);
            }
        }
        ladder(0, METRO_FLOOR, BED, METRO_LADDER_Z, Direction.EAST);
        put(0, WALKWAY, METRO_LADDER_Z, Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.FACING, Direction.EAST).setValue(TrapDoorBlock.HALF, Half.TOP));
        put(0, FLOOR, METRO_LADDER_Z, AIR);
        text(-1, FLOOR + 1, METRO_LADDER_Z, Direction.EAST, Component.literal("METRO").withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD), 1);
    }

    // ---------------------------------------------------------------- side rooms

    private void room() {
        for (int x = 7; x <= 13; x++) {
            for (int z = 4; z <= 12; z++) {
                boolean wall = x == 7 || x == 13 || z == 4 || z == 12;
                if (x == 7 && !(z == 8 || z == 9)) continue;
                put(x, BED, z, Blocks.DEEPSLATE_BRICKS);
                put(x, WALKWAY, z, hash(x, 6, z) < 0.2f ? Blocks.CRACKED_STONE_BRICKS : Blocks.POLISHED_ANDESITE);
                for (int y = FLOOR; y < CEILING; y++) {
                    if (wall && !(x == 7 && y < CEILING - 1)) put(x, y, z, brick(x, y, z));
                    else put(x, y, z, AIR);
                }
                put(x, CEILING, z, brick(x, CEILING, z));
            }
        }
        for (int z = 8; z <= 9; z++) put(6, FLOOR, z, AIR);
        switch (piece.room()) {
            case PUMPS -> pumps();
            case SMUGGLERS -> smugglers();
            case HERMIT -> hermit();
            case NEST -> nest();
            case MUTANTS -> mutants();
            default -> { }
        }
    }

    private void pumps() {
        for (int z : new int[]{5, 7, 10}) {
            put(12, FLOOR, z, Blocks.WAXED_COPPER_BLOCK);
            put(12, FLOOR + 1, z, Blocks.WAXED_EXPOSED_CUT_COPPER);
            for (int y = FLOOR + 2; y < CEILING; y++) put(12, y, z, Blocks.POLISHED_BASALT);
            put(11, FLOOR, z, Blocks.SMOOTH_STONE_SLAB);
        }
        put(8, FLOOR, 5, Blocks.CAULDRON);
        put(9, FLOOR, 5, Blocks.SMITHING_TABLE);
        put(8, CEILING - 1, 11, Blocks.REDSTONE_LAMP);
        chest(10, FLOOR, 11, Direction.NORTH, loot("sewer_cache"));
        crowd(CreatureTypes.RADROACH.get(), new int[][]{{9, 8}, {10, 9}});
        text(7, FLOOR + 1, 10, Direction.WEST, Component.literal("PUMPS").withStyle(ChatFormatting.YELLOW), 1);
    }

    private void smugglers() {
        bed(11, FLOOR, 5, Direction.EAST, Blocks.BROWN_BED);
        bed(11, FLOOR, 7, Direction.EAST, Blocks.GRAY_BED);
        put(9, FLOOR, 5, Blocks.BARREL);
        put(8, FLOOR, 5, Blocks.BARREL);
        put(8, FLOOR + 1, 5, WastelandMaterials.SCRAP_HEAP.get());
        hangLantern(10, 8);
        chest(12, FLOOR, 10, Direction.WEST, loot("sewer_stash"));
        chest(12, FLOOR, 11, Direction.WEST, loot("raider_camp"));
        crowd(CreatureTypes.RAIDER.get(), new int[][]{{9, 7}, {10, 10}, {11, 9}});
    }

    // Behind a door, and glad about a visitor
    private void hermit() {
        for (int y = FLOOR; y < CEILING - 1; y++) put(7, y, 9, brick(7, y, 9));
        put(7, FLOOR + 2, 8, brick(7, FLOOR + 2, 8));
        door(7, FLOOR, 8, Blocks.SPRUCE_DOOR, Direction.EAST);
        put(6, FLOOR, 7, Blocks.LANTERN);
        for (int x = 9; x <= 11; x++) for (int z = 7; z <= 9; z++) put(x, FLOOR, z, Blocks.GREEN_CARPET);
        bed(11, FLOOR, 11, Direction.EAST, Blocks.GREEN_BED);
        put(12, FLOOR, 5, Blocks.BOOKSHELF);
        put(12, FLOOR + 1, 5, Blocks.BOOKSHELF);
        put(11, FLOOR, 5, Blocks.CRAFTING_TABLE);
        put(9, FLOOR, 5, Blocks.FURNACE.defaultBlockState().setValue(net.minecraft.world.level.block.FurnaceBlock.FACING, Direction.SOUTH));
        put(8, FLOOR, 11, Blocks.BARREL);
        put(9, FLOOR, 11, WastelandPlants.GLOWING_MUSHROOM.get());
        hangLantern(10, 8);
        text(7, FLOOR + 2, 8, Direction.WEST, Component.literal("KNOCK FIRST").withStyle(ChatFormatting.WHITE), 0.7f);
        resident(Survivor.Role.SCAVENGER, 10, FLOOR, 10, 3);
    }

    private void nest() {
        for (int x = 8; x <= 12; x++) {
            for (int z = 5; z <= 11; z++) {
                int height = (int) Math.round((x - 9.5) * 0.7 + smooth(x, 7, z, 3) * 1.6 - 0.4);
                put(x, WALKWAY, z, Blocks.PACKED_MUD);
                for (int y = 0; y < Math.min(3, height); y++) put(x, FLOOR + y, z, hash(x, y, z) < 0.12f ? Blocks.BONE_BLOCK : Blocks.COARSE_DIRT);
            }
        }
        chest(9, FLOOR, 5, Direction.SOUTH, loot("sewer_cache"));
        crowd(CreatureTypes.MOLE_RAT.get(), new int[][]{{8, 7}, {9, 8}, {9, 10}, {8, 10}});
    }

    private void mutants() {
        put(11, FLOOR, 8, Blocks.CAMPFIRE);
        for (int[] at : new int[][]{{12, 5}, {8, 11}, {12, 11}}) {
            put(at[0], FLOOR, at[1], WastelandMaterials.SCRAP_HEAP.get());
            if (at[0] == 12) put(at[0], FLOOR + 1, at[1], Blocks.SKELETON_SKULL);
        }
        for (int z : new int[]{6, 10}) {
            for (int y = CEILING - 1; y > CEILING - 3; y--) put(12, y, z, Blocks.CHAIN);
        }
        chest(9, FLOOR, 5, Direction.SOUTH, loot("sewer_stash"));
        crowd(CreatureTypes.SUPER_MUTANT.get(), new int[][]{{9, 7}, {10, 10}});
    }

    private void hangLantern(int x, int z) {
        put(x, CEILING - 1, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    // ---------------------------------------------------------------- crossings

    private void crossing() {
        for (int x = -1; x <= 7; x++) {
            for (int z = -1; z <= 7; z++) {
                boolean edgeX = x == -1 || x == 7, edgeZ = z == -1 || z == 7;
                if (edgeX != edgeZ) {
                    Direction side = edgeX ? (x < 0 ? Direction.WEST : Direction.EAST) : z < 0 ? Direction.NORTH : Direction.SOUTH;
                    if (isOpen(side) || (piece.detail >> 4 & 1 << side.get2DDataValue()) != 0) continue; // a metro station has its own wall
                }
                boolean middleX = x >= 2 && x <= 4, middleZ = z >= 2 && z <= 4;
                boolean channel = middleX && middleZ || middleX && isOpen(z < 2 ? Direction.NORTH : Direction.SOUTH)
                        || middleZ && isOpen(x < 2 ? Direction.WEST : Direction.EAST);
                column(x, z, edgeX || edgeZ, channel);
                if (!edgeX && !edgeZ && hash(x, 4, z) < 0.06f) threads(x, CEILING - 1, z);
            }
        }
        // Somewhere to cross each channel
        for (int i = 2; i <= 4; i++) {
            if (isOpen(Direction.NORTH)) put(i, WALKWAY, 1, flat());
            if (isOpen(Direction.SOUTH)) put(i, WALKWAY, 5, flat());
            if (isOpen(Direction.WEST)) put(1, WALKWAY, i, flat());
            if (isOpen(Direction.EAST)) put(5, WALKWAY, i, flat());
        }
        int open = Integer.bitCount(piece.detail & 15);
        boolean busy = random.nextFloat() < 0.5f;
        if (open == 1) {
            boolean north = isOpen(Direction.SOUTH) || isOpen(Direction.EAST);
            chest(north ? 0 : 6, FLOOR, north ? 0 : 6, north ? Direction.EAST : Direction.WEST, loot(busy ? "sewer_stash" : "sewer_cache"));
            crowd(busy ? CreatureTypes.CAVE_GHOUL.get() : CreatureTypes.MOLE_RAT.get(), new int[][]{{1, 5}, {5, 1}, {5, 5}});
        } else if (open >= 3 && busy) {
            crowd(CreatureTypes.CAVE_GHOUL.get(), new int[][]{{0, 0}, {6, 6}});
        }
    }

    private boolean isOpen(Direction side) {
        return (piece.detail & 1 << side.get2DDataValue()) != 0;
    }

    // ---------------------------------------------------------------- the cistern

    /** A flooded hall on pillars, with a ledge around it and an island in the middle. Something old lives in it. */
    private void cistern() {
        for (int x = 7; x <= 28; x++) {
            for (int z = 0; z <= LAST; z++) {
                boolean wall = x == 7 || x == 28 || z == 0 || z == LAST;
                boolean pillar = (x == 13 || x == 14 || x == 21 || x == 22) && (z == 6 || z == 7 || z == 14 || z == 15);
                boolean ledge = x <= 9 || x >= 26 || z <= 2 || z >= LAST - 2;
                boolean island = x >= 16 && x <= 19 && z >= 9 && z <= 12;
                put(x, POOL_BED, z, Blocks.DEEPSLATE_BRICKS);
                for (int y = POOL_BED + 1; y < CISTERN_CEILING; y++) {
                    boolean way = x == 7 && z >= 9 && z <= 12 && y >= FLOOR && y < FLOOR + 3;
                    if (way) put(x, y, z, AIR);
                    else if (wall) put(x, y, z, brick(x, y, z));
                    else if (pillar) put(x, y, z, y == CISTERN_CEILING - 1 || y == WALKWAY ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : brick(x, y, z));
                    else if (y <= WALKWAY) put(x, y, z, ledge || island ? brick(x, y, z) : Blocks.WATER.defaultBlockState());
                    else put(x, y, z, AIR);
                }
                put(x, CISTERN_CEILING, z, brick(x, CISTERN_CEILING, z));
                if (wall || pillar) continue;
                if (hash(x, 8, z) < 0.06f) threads(x, CISTERN_CEILING - 1, z);
                if ((ledge || island) && hash(x, 9, z) < 0.07f) put(x, FLOOR, z, WastelandPlants.GLOWING_MUSHROOM.get());
            }
        }
        // What is left of a footbridge
        for (int x = 10; x <= 15; x++) {
            for (int z = 10; z <= 11; z++) if (hash(x, 10, z) < 0.55f) put(x, WALKWAY, z, Blocks.SPRUCE_PLANKS);
        }
        for (int[] at : new int[][]{{7, 5}, {28, 5}, {28, 16}}) put(at[0], FLOOR + 2, at[1], Blocks.SEA_LANTERN);
        for (int z = 9; z <= 12; z++) put(6, FLOOR, z, AIR);
        put(18, FLOOR, 9, Blocks.BONE_BLOCK);
        put(16, FLOOR, 12, Blocks.SKELETON_SKULL);
        chest(17, FLOOR, 10, Direction.WEST, loot("sewer_stash"));
        chest(17, FLOOR, 11, Direction.WEST, loot("sewer_stash"));
        chest(27, FLOOR, 19, Direction.WEST, loot("sewer_cache"));
        text(7, FLOOR + 1, 14, Direction.WEST, Component.literal("DO NOT FEED\nTHE GATOR").withStyle(ChatFormatting.YELLOW), 1);
        inhabitant(CreatureTypes.SEWER_GATOR.get(), 23, WALKWAY, 10, SewerGatorEntity::setOld);
        inhabitant(CreatureTypes.SEWER_GATOR.get(), 17, WALKWAY, 16);
    }
}
