package net.cozy.nukemod.wasteland.ruins;

import net.cozy.nukemod.creatures.CreatureTypes;
import net.cozy.nukemod.entities.ModEntities;
import net.cozy.nukemod.materials.WastelandMaterials;
import net.cozy.nukemod.wasteland.plants.WastelandPlants;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Draws one {@link MetroPiece}. From top to bottom: the street, a ticket hall, and the platforms
 * with a track between them. The floor heights are those of the block you stand on.
 */
class MetroBuilder extends StructureCanvas {

    static final String[] STATION_NAMES = {"UNION SQUARE", "CITY HALL", "LIBERTY ST", "RIVERSIDE", "GRAND CENTRAL", "OLD TOWN",
            "MARKET ST", "PARK AVENUE", "UNIVERSITY", "HARBOR", "FIFTH STREET", "MEMORIAL", "INDUSTRY PARK", "WESTGATE", "HOSPITAL", "STADIUM"};

    private static final int TRACK = -19, PLATFORM = -18, CEILING = -11, HALL = -10, HALL_CEILING = -5;
    private static final int TUNNEL_CEILING = -13;
    private static final int LAST = RuinsStructure.LOT - 1;
    private static final int MIDDLE = RuinsStructure.ROAD / 2;

    private static final Block[] LINE_COLORS = {Blocks.RED_CONCRETE, Blocks.BLUE_CONCRETE};
    private static final Block[] DEBRIS = {Blocks.COBBLESTONE, Blocks.CRACKED_STONE_BRICKS, Blocks.COBBLED_DEEPSLATE, Blocks.STONE_BRICKS};

    private final MetroPiece piece;
    private final RandomSource random; // gives the same numbers in every chunk

    MetroBuilder(MetroPiece piece, WorldGenLevel level, BoundingBox chunk) {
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
            case STATION -> station();
            case TUNNEL -> tunnel();
            case CROSSING -> crossing();
        }
    }

    // ---------------------------------------------------------------- station

    private void station() {
        boolean blocked = random.nextFloat() < 0.35f;
        platforms();
        ticketHall();
        platformStairs(-3, 9, -1);
        platformStairs(8, 12, 1);

        fill(0, 1, 0, 6, 6, LAST, AIR); // cars and lamps in the way
        entrance(4, 1, 1, false);
        entrance(1, 20, -1, blocked);
        inhabitants();
    }

    // Solid all around, so no cave, water or lava gets in
    private void platforms() {
        for (int x = -7; x <= 13; x++) {
            for (int z = 0; z <= LAST; z++) {
                boolean wall = x == -7 || x == 13 || z == 0 || z == LAST;
                boolean trench = x >= 1 && x <= 5;
                boolean edge = x == 0 || x == 6;
                put(x, TRACK - 1, z, Blocks.DEEPSLATE_BRICKS);
                put(x, TRACK, z, trench ? trackBed(x, z) : Blocks.DEEPSLATE_BRICKS);
                if (trench) put(x, PLATFORM, z, AIR);
                else put(x, PLATFORM, z, edge ? Blocks.YELLOW_CONCRETE : floor(x, PLATFORM, z));
                for (int y = PLATFORM + 1; y < CEILING; y++) {
                    boolean mouth = x >= 0 && x <= 6 && y < TUNNEL_CEILING;
                    if (wall && !mouth) put(x, y, z, tiles(x, y, z, PLATFORM));
                    else put(x, y, z, AIR);
                }
                boolean lamp = !wall && z % 5 == 3 && (x == -4 || x == 10 || x == MIDDLE);
                put(x, CEILING, z, lamp ? lamp(x, z) : z % 5 == 0 ? Blocks.POLISHED_DEEPSLATE : Blocks.GRAY_CONCRETE);
                if (!wall && !trench && !edge && hash(x, 10, z) < 0.05f) put(x, PLATFORM + 1, z, Blocks.COBBLESTONE_SLAB);
            }
        }
        for (int z = 0; z <= LAST; z++) rail(MIDDLE, z, RailShape.NORTH_SOUTH);

        for (int x : new int[]{-1, 7}) {
            for (int z : new int[]{4, 8, 13, 17}) {
                for (int y = PLATFORM + 1; y < CEILING; y++) put(x, y, z, y == PLATFORM + 4 ? LINE_COLORS[piece.line] : Blocks.POLISHED_DEEPSLATE);
            }
        }
        for (int i = 0; i < 3; i++) {
            stairs(-6, PLATFORM + 1, 14 + i, Blocks.WARPED_STAIRS, Direction.WEST);
            stairs(12, PLATFORM + 1, 5 + i, Blocks.WARPED_STAIRS, Direction.EAST);
        }
        put(-6, PLATFORM + 1, 18, Blocks.CAULDRON);
        put(12, PLATFORM + 1, 3, Blocks.BARREL);
        put(12, PLATFORM + 2, 3, Blocks.DISPENSER);

        Component name = Component.literal(STATION_NAMES[piece.name()]).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD);
        text(-7, PLATFORM + 5, 11, Direction.EAST, name, 2.5f);
        text(13, PLATFORM + 5, 10, Direction.WEST, name, 2.5f);
    }

    private void ticketHall() {
        for (int x = -4; x <= 10; x++) {
            for (int z = 0; z <= LAST; z++) {
                boolean wall = x == -4 || x == 10 || z == 0 || z == LAST;
                put(x, HALL, z, floor(x, HALL, z));
                for (int y = HALL + 1; y < HALL_CEILING; y++) {
                    if (wall) put(x, y, z, tiles(x, y, z, HALL));
                    else put(x, y, z, AIR);
                }
                put(x, HALL_CEILING, z, !wall && x % 4 == 0 && z % 5 == 2 ? lamp(x, z) : Blocks.GRAY_CONCRETE);
            }
        }
        // Ticket barriers. The gates in the middle are open.
        for (int z = 1; z < LAST; z++) {
            boolean gate = z == 10 || z == 11, post = z == 9 || z == 12;
            if (gate) continue;
            if (z >= 4) put(-1, HALL + 1, z, post ? Blocks.POLISHED_DEEPSLATE_WALL : Blocks.IRON_BARS);
            if (z <= 17) put(7, HALL + 1, z, post ? Blocks.POLISHED_DEEPSLATE_WALL : Blocks.IRON_BARS);
        }
        // A newsstand
        for (int z = 2; z <= 6; z++) {
            put(0, HALL + 1, z, Blocks.BOOKSHELF);
            if (hash(0, 11, z) < 0.6f) put(0, HALL + 2, z, Blocks.BOOKSHELF);
            if (z != 4) put(2, HALL + 1, z, Blocks.SPRUCE_PLANKS);
        }
        chest(1, HALL + 1, 2, Direction.SOUTH, loot("metro_station"));
        // The ticket office
        for (int x = 4; x <= 6; x++) {
            for (int z = 15; z <= 19; z++) {
                boolean wall = x != 5 || z == 15 || z == 19;
                for (int y = HALL + 1; y < HALL_CEILING; y++) {
                    if (!wall || x == 5 && z == 15 && y <= HALL + 2) continue;
                    boolean window = y == HALL + 2 && z > 15 && z < 19;
                    put(x, y, z, window ? Blocks.GRAY_STAINED_GLASS : Blocks.STRIPPED_SPRUCE_WOOD);
                }
            }
        }
        chest(5, HALL + 1, 18, Direction.NORTH, loot("metro_station"));
        text(5, HALL + 3, 15, Direction.NORTH, Component.literal("TICKETS").withStyle(ChatFormatting.WHITE), 0.9f);
        // Vending machines
        for (int z : new int[]{14, 16}) {
            put(-3, HALL + 1, z, LINE_COLORS[piece.line]);
            put(-3, HALL + 2, z, Blocks.DISPENSER);
        }
    }

    // Two wide, from the gates down to a platform. The first step takes the place of the floor.
    private void platformStairs(int x0, int z0, int dir) {
        Direction up = dir > 0 ? Direction.NORTH : Direction.SOUTH;
        for (int x = x0; x <= x0 + 1; x++) {
            for (int i = 0; i < HALL - PLATFORM; i++) {
                int y = HALL - i, z = z0 + i * dir;
                for (int above = y + 1; above <= y + 3; above++) put(x, above, z, AIR);
                stairs(x, y, z, Blocks.STONE_BRICK_STAIRS, up);
                for (int below = y - 1; below > PLATFORM; below--) put(x, below, z, tiles(x, below, z, PLATFORM));
            }
            put(x, HALL + 1, z0 + 5 * dir, Blocks.IRON_BARS); // around the hole
        }
    }

    /** From the street to the ticket hall, two wide with a wall on both sides. */
    private void entrance(int x0, int z0, int dir, boolean blocked) {
        Direction up = dir > 0 ? Direction.NORTH : Direction.SOUTH;
        for (int i = 0; i < -HALL; i++) {
            int z = z0 + i * dir, step = -i;
            for (int x = x0 - 1; x <= x0 + 2; x++) {
                boolean side = x == x0 - 1 || x == x0 + 2;
                if (side) {
                    for (int y = Math.max(step, HALL_CEILING); y <= Math.min(0, step + 4); y++) put(x, y, z, tiles(x, y, z, HALL));
                    if (i < 6) {
                        put(x, 0, z, Blocks.SMOOTH_STONE);
                        put(x, 1, z, Blocks.STONE_BRICK_WALL);
                    }
                    continue;
                }
                for (int y = step + 1; y <= step + 4; y++) {
                    boolean roof = y == step + 4 && y <= 0;
                    if (blocked && i >= 3 && y < Math.min(1, step + 4)) put(x, y, z, debris(x, y, z));
                    else put(x, y, z, roof ? (y == 0 ? Blocks.GRAY_CONCRETE : Blocks.POLISHED_DEEPSLATE).defaultBlockState() : AIR);
                }
                stairs(x, step, z, Blocks.STONE_BRICK_STAIRS, up);
                int bottom = step > HALL_CEILING ? step - 1 : HALL + 1;
                for (int y = step - 1; y >= bottom; y--) put(x, y, z, Blocks.STONE_BRICKS);
            }
        }
        for (int x = x0 - 1; x <= x0 + 2; x++) put(x, 1, z0 + 6 * dir, Blocks.STONE_BRICK_WALL);

        // The sign over the steps
        int front = z0 - dir;
        for (int x = x0 - 1; x <= x0 + 2; x++) {
            boolean post = x == x0 - 1 || x == x0 + 2;
            put(x, 0, front, Blocks.SMOOTH_STONE);
            for (int y = 1; y <= 3 && post; y++) put(x, y, front, Blocks.POLISHED_DEEPSLATE_WALL);
            put(x, 4, front, LINE_COLORS[piece.line]);
            if (post) put(x, 5, front, blocked ? Blocks.REDSTONE_LAMP : Blocks.SEA_LANTERN);
        }
        Component sign = Component.literal("METRO").withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD);
        text(x0 + 0.5, 4, front, up, sign, 3);
        text(x0 + 0.5, 4, front, up.getOpposite(), sign, 3);
    }

    // ---------------------------------------------------------------- who lives there

    private void inhabitants() {
        int floor = PLATFORM + 1;
        switch (piece.style()) {
            case GHOULS -> {
                car(1, 2);
                car(11, 3);
                chest(4, floor, 19, Direction.NORTH, loot("metro_station"));
                for (int[] at : new int[][]{{-4, 13}, {-5, 5}, {0, 15}, {11, 9}, {10, 4}, {3, 5}}) inhabitant(ModEntities.SMART_ZOMBIE.get(), at[0], floor, at[1]);
                for (int[] at : new int[][]{{0, 10}, {6, 12}}) inhabitant(ModEntities.SMART_ZOMBIE.get(), at[0], HALL + 1, at[1]);
            }
            case RAIDERS -> raiderCamp(floor);
            case FLOODED -> {
                flood(floor);
                chest(-6, floor, 20, Direction.EAST, loot("metro_station"));
                inhabitant(CreatureTypes.BOG_LURKER.get(), 3, PLATFORM, 10);
                inhabitant(CreatureTypes.GLOWING_ONE.get(), 10, floor, 9);
                for (int[] at : new int[][]{{-4, 12}, {11, 14}, {0, 6}}) inhabitant(ModEntities.SMART_ZOMBIE.get(), at[0], floor, at[1]);
            }
            case ROACHES -> {
                car(6, 1);
                chest(3, floor, 14, Direction.NORTH, loot("metro_station"));
                nest(floor);
                for (int[] at : new int[][]{{-5, 13}, {-4, 9}, {0, 11}, {6, 9}, {11, 12}, {10, 5}, {12, 17}, {3, 9}}) inhabitant(CreatureTypes.RADROACH.get(), at[0], floor, at[1]);
                for (int[] at : new int[][]{{1, 9}, {5, 12}}) inhabitant(CreatureTypes.RADROACH.get(), at[0], HALL + 1, at[1]);
            }
        }
    }

    private void raiderCamp(int floor) {
        // A bridge between the platforms
        for (int x = 1; x <= 5; x++) for (int z = 10; z <= 12; z++) put(x, PLATFORM, z, Blocks.SPRUCE_PLANKS);
        for (int x : new int[]{-4, 10}) put(x, floor, 12, Blocks.CAMPFIRE);
        for (int z : new int[]{11, 14}) {
            bed(-5, floor, z == 11 ? 10 : 12, Direction.WEST, Blocks.BROWN_BED);
            bed(11, floor, z, Direction.EAST, Blocks.GRAY_BED);
        }
        // Cover at the tunnel mouths, with a way past it
        for (int z : new int[]{1, 20}) {
            for (int x = 1; x <= 4; x++) put(x, PLATFORM, z, hash(x, 12, z) < 0.4f ? WastelandMaterials.SCRAP_HEAP.get() : Blocks.COBBLESTONE);
            for (int x = 2; x <= 3; x++) put(x, PLATFORM + 1, z, Blocks.IRON_BARS);
        }
        for (int[] at : new int[][]{{0, 4}, {0, 17}, {6, 4}, {6, 17}}) {
            put(at[0], floor, at[1], Blocks.COBBLESTONE_WALL);
            put(at[0], floor + 1, at[1], Blocks.LANTERN);
        }
        for (int[] at : new int[][]{{-3, 13}, {9, 10}, {3, 11}}) {
            put(at[0], CEILING - 1, at[1], Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }
        put(12, floor, 9, Blocks.BARREL);
        chest(12, floor, 10, Direction.WEST, loot("raider_camp"));
        chest(-6, floor, 9, Direction.EAST, loot("metro_stash"));
        for (int[] at : new int[][]{{-5, 14}, {10, 8}, {3, 12}, {11, 17}, {-5, 5}}) inhabitant(CreatureTypes.RAIDER.get(), at[0], floor, at[1]);
        for (int[] at : new int[][]{{0, 10}, {6, 12}}) inhabitant(CreatureTypes.RAIDER.get(), at[0], HALL + 1, at[1]);
    }

    // Low walls keep the water out of the tunnels
    private void flood(int floor) {
        for (int x = 1; x <= 5; x++) {
            for (int z = 0; z <= LAST; z++) {
                boolean dam = z <= 1 || z >= LAST - 1;
                put(x, PLATFORM, z, dam ? Blocks.MUD_BRICKS : Blocks.WATER);
                if (!dam) put(x, TRACK, z, hash(x, 13, z) < 0.5f ? Blocks.MUD : Blocks.CLAY);
            }
        }
        for (int x = -6; x <= 12; x++) {
            for (int z = 1; z < LAST; z++) {
                boolean trench = x >= 1 && x <= 5, steps = x >= -3 && x <= -2 && z <= 9 || x >= 8 && x <= 9 && z >= 12;
                if (trench || steps || x == -1 || x == 7) continue;
                if (hash(x, 14, z) < 0.12f) put(x, PLATFORM, z, Blocks.MOSSY_STONE_BRICKS);
                if (hash(x, 15, z) < 0.05f) put(x, floor, z, WastelandPlants.GLOWING_MUSHROOM.get());
            }
        }
    }

    private void nest(int floor) {
        for (int x = -6; x <= -4; x++) {
            for (int z = 1; z <= 6; z++) {
                int height = Math.round(smooth(x, 16, z, 3) * 3);
                if (z >= 2) for (int y = 0; y < height; y++) put(x, floor + y, z, y == height - 1 ? Blocks.MUD : Blocks.PACKED_MUD);
            }
        }
        for (int i = 0; i < 16; i++) {
            put(-6 + random.nextInt(19), CEILING - 1 - random.nextInt(2), 1 + random.nextInt(20), Blocks.COBWEB);
        }
    }

    /** One train car, 10 long and 5 wide, standing on the track. You can walk through it. */
    private void car(int z0, int salt) {
        for (int i = 0; i < 10; i++) {
            int z = z0 + i;
            boolean end = i == 0 || i == 9;
            boolean door = i == 2 || i == 3 || i == 6 || i == 7;
            for (int x = 1; x <= 5; x++) {
                boolean side = x == 1 || x == 5;
                put(x, PLATFORM, z, Blocks.POLISHED_ANDESITE);
                for (int y = PLATFORM + 1; y <= PLATFORM + 3; y++) {
                    boolean gap = side ? door && y <= PLATFORM + 2 : !end || x == MIDDLE && y <= PLATFORM + 2;
                    boolean window = y == PLATFORM + 2 && !(side && end);
                    if (gap || hash(x + salt * 20, y, z) < 0.05f) put(x, y, z, AIR);
                    else if (window) put(x, y, z, hash(x, y + 40, z) < 0.55f ? Blocks.GRAY_STAINED_GLASS.defaultBlockState() : AIR);
                    else put(x, y, z, y == PLATFORM + 1 ? LINE_COLORS[piece.line] : hash(x, y, z) < 0.15f ? Blocks.WEATHERED_CUT_COPPER : Blocks.LIGHT_GRAY_CONCRETE);
                }
                put(x, PLATFORM + 4, z, side ? Blocks.POLISHED_DEEPSLATE : Blocks.SMOOTH_STONE);
            }
            if (i == 1 || i == 4 || i == 5 || i == 8) {
                if (hash(2, 17, z) < 0.8f) stairs(2, PLATFORM + 1, z, Blocks.WARPED_STAIRS, Direction.WEST);
                if (hash(4, 17, z) < 0.8f) stairs(4, PLATFORM + 1, z, Blocks.WARPED_STAIRS, Direction.EAST);
            }
        }
    }

    // ---------------------------------------------------------------- tunnels

    private void tunnel() {
        int event = random.nextInt(100);
        boolean room = random.nextFloat() < 0.45f;
        for (int z = 0; z <= LAST; z++) {
            for (int x = -1; x <= 7; x++) tunnelColumn(x, z, x == -1 || x == 7, z % 5 == 0);
            rail(MIDDLE, z, RailShape.NORTH_SOUTH);
            if (z % 10 == 5) put(z == 5 ? -1 : 7, PLATFORM + 3, z, hash(1, 18, z) < 0.35f ? Blocks.SEA_LANTERN : Blocks.REDSTONE_LAMP);
        }
        if (event < 35) {
            car(6, 4);
            chest(4, PLATFORM + 1, 14, Direction.NORTH, loot("metro_station"));
            inhabitant(ModEntities.SMART_ZOMBIE.get(), 3, PLATFORM + 1, 9);
        } else if (event < 65) {
            caveIn();
        } else if (event < 85) {
            for (int i = 0; i < 12; i++) put(random.nextInt(7), TUNNEL_CEILING - 1 - random.nextInt(2), 3 + random.nextInt(16), Blocks.COBWEB);
            for (int z = 8; z <= 12; z += 2) inhabitant(CreatureTypes.RADROACH.get(), 2, PLATFORM, z);
        }
        if (event % 2 == 0) inhabitant(ModEntities.SMART_ZOMBIE.get(), 1, PLATFORM, 18);
        if (room) workshop();
    }

    private void tunnelColumn(int x, int z, boolean wall, boolean rib) {
        put(x, TRACK - 1, z, Blocks.DEEPSLATE_BRICKS);
        put(x, TRACK, z, wall ? Blocks.DEEPSLATE_BRICKS : trackBed(x, z));
        for (int y = PLATFORM; y < TUNNEL_CEILING; y++) {
            if (wall) put(x, y, z, rib ? Blocks.POLISHED_DEEPSLATE : concrete(x, y, z));
            else put(x, y, z, AIR);
        }
        put(x, TUNNEL_CEILING, z, rib ? Blocks.POLISHED_DEEPSLATE : concrete(x, TUNNEL_CEILING, z));
    }

    // Part of the roof came down. There is always room to get past on one side.
    private void caveIn() {
        for (int x = 2; x <= 6; x++) {
            for (int z = 5; z <= 16; z++) {
                double away = Math.hypot((x - 6) / 1.3, (z - 10.5) / 1.6);
                int height = (int) Math.round(4.6 - away * 1.3 + smooth(x, 19, z, 3) * 1.5);
                for (int y = 0; y < Math.min(5, height); y++) put(x, PLATFORM + y, z, debris(x, y, z));
            }
        }
    }

    // A room for the people who kept the trains running
    private void workshop() {
        for (int x = 8; x <= 13; x++) {
            for (int z = 8; z <= 14; z++) {
                boolean wall = x == 13 || z == 8 || z == 14;
                put(x, TRACK - 1, z, Blocks.DEEPSLATE_BRICKS);
                put(x, TRACK, z, Blocks.POLISHED_ANDESITE);
                for (int y = PLATFORM; y <= PLATFORM + 3; y++) {
                    if (wall) put(x, y, z, concrete(x, y, z));
                    else put(x, y, z, AIR);
                }
                put(x, PLATFORM + 4, z, x == 10 && z == 11 ? Blocks.SEA_LANTERN : Blocks.GRAY_CONCRETE);
            }
        }
        // In front of any rubble
        for (int y = PLATFORM; y <= PLATFORM + 2; y++) for (int x = 2; x <= 6; x++) put(x, y, 11, x == MIDDLE && y == PLATFORM ? railState(RailShape.NORTH_SOUTH) : AIR);
        door(7, PLATFORM, 11, Blocks.SPRUCE_DOOR, Direction.EAST);
        put(8, PLATFORM, 9, Blocks.CRAFTING_TABLE);
        put(9, PLATFORM, 9, Blocks.SMITHING_TABLE);
        put(12, PLATFORM, 9, Blocks.BARREL);
        put(10, PLATFORM, 13, Blocks.LIGHTNING_ROD);
        for (int y = 0; y < 3; y++) put(12, PLATFORM + y, 13, y == 1 ? Blocks.REDSTONE_LAMP : Blocks.WAXED_COPPER_BLOCK);
        chest(12, PLATFORM, 11, Direction.WEST, loot("metro_stash"));
    }

    // ---------------------------------------------------------------- crossings

    private void crossing() {
        for (int x = -1; x <= 7; x++) {
            for (int z = -1; z <= 7; z++) {
                boolean edgeX = x == -1 || x == 7, edgeZ = z == -1 || z == 7;
                if (edgeX != edgeZ && isOpen(edgeX ? (x < 0 ? Direction.WEST : Direction.EAST) : z < 0 ? Direction.NORTH : Direction.SOUTH)) continue;
                tunnelColumn(x, z, edgeX || edgeZ, edgeX && edgeZ);
            }
        }
        for (int i = 0; i <= 6; i++) {
            if (isOpen(Direction.NORTH) && i < 3 || isOpen(Direction.SOUTH) && i > 3) rail(MIDDLE, i, RailShape.NORTH_SOUTH);
            if (isOpen(Direction.WEST) && i < 3 || isOpen(Direction.EAST) && i > 3) rail(i, MIDDLE, RailShape.EAST_WEST);
        }
        int open = Integer.bitCount(piece.detail);
        if (open == 1) deadEnd();
        if (open < 3) return;
        for (int x : new int[]{1, 5}) for (int z : new int[]{1, 5}) put(x, TUNNEL_CEILING, z, hash(x, 20, z) < 0.5f ? Blocks.SEA_LANTERN : Blocks.REDSTONE_LAMP);
        inhabitant(ModEntities.SMART_ZOMBIE.get(), 1, PLATFORM, 1);
        inhabitant(ModEntities.SMART_ZOMBIE.get(), 5, PLATFORM, 5);
    }

    private boolean isOpen(Direction side) {
        return (piece.detail & 1 << side.get2DDataValue()) != 0;
    }

    // The tunnel is buried from here on
    private void deadEnd() {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (!isOpen(side)) continue;
            for (int x = 0; x <= 6; x++) {
                for (int z = 0; z <= 6; z++) {
                    int in = side.getAxis() == Direction.Axis.Z ? (side == Direction.NORTH ? z : 6 - z) : side == Direction.WEST ? x : 6 - x;
                    int height = Math.round((in - 2) * 1.2f + smooth(x, 21, z, 3) * 2 - 0.6f);
                    if (in < 2) continue;
                    for (int y = 0; y < Math.min(5, height); y++) put(x, PLATFORM + y, z, debris(x, y, z));
                }
            }
            int x = side == Direction.WEST ? 1 : side == Direction.EAST ? 5 : 5, z = side == Direction.NORTH ? 1 : side == Direction.SOUTH ? 5 : 5;
            if (hash(0, 22, 0) < 0.5f) chest(x, PLATFORM, z, side, loot("metro_station"));
        }
    }

    // ---------------------------------------------------------------- blocks

    private void rail(int x, int z, RailShape shape) {
        if (hash(x, 23, z) < 0.85f) put(x, PLATFORM, z, railState(shape));
    }

    private static BlockState railState(RailShape shape) {
        return Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, shape);
    }

    private Block trackBed(int x, int z) {
        float roll = hash(x, 24, z);
        return roll < 0.2f ? Blocks.COBBLED_DEEPSLATE : roll < 0.35f ? Blocks.COBBLESTONE : roll < 0.45f ? Blocks.COARSE_DIRT : Blocks.DEEPSLATE_TILES;
    }

    private Block floor(int x, int y, int z) {
        if (isHole(x, y, z, 0.25f)) return hash(x, y, z) < 0.5f ? Blocks.COBBLESTONE : Blocks.CRACKED_STONE_BRICKS;
        return Blocks.POLISHED_ANDESITE;
    }

    // White tiles with a stripe in the color of the line
    private Block tiles(int x, int y, int z, int floor) {
        if (isHole(x, y, z, 0.25f)) return hash(x, y, z) < 0.5f ? Blocks.CRACKED_STONE_BRICKS : Blocks.MOSSY_STONE_BRICKS;
        return y == floor + 1 ? Blocks.GRAY_CONCRETE : y == floor + 3 ? LINE_COLORS[piece.line] : Blocks.QUARTZ_BRICKS;
    }

    private Block concrete(int x, int y, int z) {
        float roll = hash(x, y, z);
        return roll < 0.08f ? Blocks.CRACKED_STONE_BRICKS : roll < 0.14f ? Blocks.MOSSY_COBBLESTONE : roll < 0.4f ? Blocks.GRAY_CONCRETE : Blocks.STONE_BRICKS;
    }

    private Block lamp(int x, int z) {
        float works = piece.style() == MetroPiece.Style.RAIDERS ? 0.4f : 0.2f;
        return hash(x, 25, z) < works ? Blocks.SEA_LANTERN : Blocks.REDSTONE_LAMP;
    }

    private BlockState debris(int x, int y, int z) {
        return DEBRIS[(int) (hash(x, y + 60, z) * DEBRIS.length)].defaultBlockState();
    }
}
