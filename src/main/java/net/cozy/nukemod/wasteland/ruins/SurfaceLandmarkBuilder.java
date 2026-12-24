package net.cozy.nukemod.wasteland.ruins;

import net.cozy.nukemod.creatures.CreatureTypes;
import net.cozy.nukemod.entities.ModEntities;
import net.cozy.nukemod.materials.WastelandMaterials;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** The landmarks above ground. */
class SurfaceLandmarkBuilder extends LandmarkBuilder {

    SurfaceLandmarkBuilder(LandmarkPiece piece, WorldGenLevel level, BoundingBox chunk) {
        super(piece, level, chunk);
    }

    @Override
    void build() {
        // The highway stands on pillars instead
        if (piece.kind != LandmarkStructure.Kind.BROKEN_HIGHWAY) prepareGround(piece.getBoundingBox());
        switch (piece.kind) {
            case RAIDER_CAMP -> raiderCamp();
            case RADIO_TOWER -> radioTower();
            case CRASHED_PLANE -> crashedPlane();
            case DINER -> diner();
            case BROKEN_HIGHWAY -> brokenHighway();
            default -> throw new IllegalStateException("Not above ground: " + piece.kind);
        }
    }

    // ---------------------------------------------------------------- raider camp

    // Tents around a fire, behind a fence of logs and scrap, with a watchtower
    private void raiderCamp() {
        for (int x = 1; x < size - 1; x++) {
            for (int z = 1; z < size - 1; z++) {
                put(x, 0, z, smooth(x, 1, z, 4) < 0.55f ? Blocks.PACKED_MUD : Blocks.GRAVEL);
                boolean fence = x == 1 || x == size - 2 || z == 1 || z == size - 2;
                boolean gate = z == 1 && Math.abs(x - size / 2) <= 1;
                if (!fence || gate) continue;
                float roll = hash(x, 2, z);
                if (roll < 0.1f) continue;
                int height = 2 + (int) (hash(x, 3, z) * 2);
                Block block = roll < 0.65f ? Blocks.STRIPPED_SPRUCE_LOG : roll < 0.78f ? WastelandMaterials.SCRAP_HEAP.get()
                        : roll < 0.9f ? Blocks.IRON_BARS : Blocks.SPRUCE_PLANKS;
                for (int y = 1; y <= height; y++) put(x, y, z, block);
            }
        }
        for (int x : new int[]{size / 2 - 2, size / 2 + 2}) {
            for (int y = 1; y <= 4; y++) put(x, y, 1, Blocks.SPRUCE_LOG);
            put(x, 5, 1, Blocks.SKELETON_SKULL);
        }

        put(13, 1, 12, Blocks.CAMPFIRE);
        for (int x = 12; x <= 14; x++) {
            stairs(x, 1, 9, Blocks.SPRUCE_STAIRS, Direction.NORTH);
            stairs(x, 1, 15, Blocks.SPRUCE_STAIRS, Direction.SOUTH);
        }
        tent(4, 5, Blocks.GREEN_WOOL);
        tent(18, 5, Blocks.BROWN_WOOL);
        tent(4, 16, Blocks.GRAY_WOOL);
        chest(6, 1, 9, Direction.NORTH, loot("raider_camp"));
        chest(20, 1, 9, Direction.NORTH, loot("raider_camp"));
        car(12, 18, 0, true, pick(CAR_COLORS));
        for (int[] at : new int[][]{{3, 13}, {23, 13}, {23, 14}, {10, 23}}) put(at[0], 1, at[1], Blocks.BARREL);
        put(23, 2, 13, Blocks.TARGET);

        // Watchtower
        for (int x : new int[]{19, 23}) {
            for (int z : new int[]{19, 23}) {
                for (int y = 1; y <= 9; y++) put(x, y, z, Blocks.SPRUCE_LOG);
            }
        }
        for (int x = 19; x <= 23; x++) {
            for (int z = 19; z <= 23; z++) {
                boolean edge = x == 19 || x == 23 || z == 19 || z == 23;
                boolean corner = (x == 19 || x == 23) && (z == 19 || z == 23);
                if (!corner) put(x, 6, z, Blocks.SPRUCE_PLANKS);
                if (edge && !corner && !(x == 19 && z == 21)) put(x, 7, z, Blocks.SPRUCE_FENCE);
                put(x, 10, z, Blocks.SPRUCE_SLAB);
            }
        }
        for (int y = 1; y <= 5; y++) put(19, y, 21, Blocks.SPRUCE_LOG);
        ladder(18, 1, 6, 21, Direction.WEST);
        chest(22, 7, 22, Direction.NORTH, loot("raider_camp"));

        // Super mutants took over some of the camps
        boolean mutants = random.nextInt(3) == 0;
        for (int[] at : mutants ? new int[][]{{10, 11}, {16, 12}, {12, 7}, {9, 14}} : new int[][]{{10, 11}, {16, 12}, {12, 7}, {9, 14}, {15, 5}}) {
            inhabitant(mutants ? CreatureTypes.SUPER_MUTANT.get() : CreatureTypes.RAIDER.get(), at[0], 1, at[1]);
        }
        if (!mutants) inhabitant(CreatureTypes.RAIDER.get(), 21, 7, 21);
    }

    // 5 wide and 6 long, open at both ends
    private void tent(int x0, int z0, Block wool) {
        for (int z = z0; z < z0 + 6; z++) {
            for (int side : new int[]{0, 4}) put(x0 + side, 1, z, wool);
            for (int side : new int[]{1, 3}) put(x0 + side, 2, z, wool);
            if (hash(x0, 4, z) > 0.15f) put(x0 + 2, 3, z, wool);
        }
        bed(x0 + 1, 1, z0 + 2, Direction.SOUTH, Blocks.RED_BED);
    }

    // ---------------------------------------------------------------- radio tower

    // A red and white mast in three parts, each narrower than the last, and a hut with a map to a vault
    private void radioTower() {
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                if (smooth(x, 1, z, 4) < 0.6f) put(x, 0, z, Blocks.GRAVEL);
            }
        }
        mastPart(8, 14, 0, 12, true);
        mastPart(9, 13, 12, 24, true);
        for (int y = 25; y <= 34; y++) put(11, y, 11, y == 34 ? Blocks.REDSTONE_BLOCK : (y / 3) % 2 == 0 ? Blocks.RED_CONCRETE : Blocks.WHITE_CONCRETE);
        put(11, 35, 11, Blocks.REDSTONE_LAMP.defaultBlockState().setValue(RedstoneLampBlock.LIT, true));
        put(11, 36, 11, Blocks.LIGHTNING_ROD);
        chest(12, 25, 11, Direction.EAST, loot("ruined_city"));

        // Hut
        for (int x = 1; x <= 6; x++) {
            for (int z = 1; z <= 6; z++) {
                boolean wall = x == 1 || x == 6 || z == 1 || z == 6;
                put(x, 0, z, Blocks.SMOOTH_STONE);
                for (int y = 1; y <= 3 && wall; y++) {
                    boolean door = x == 6 && z == 3 && y <= 2;
                    boolean window = y == 2 && (z == 1 || x == 1) && (x + z) % 3 == 1;
                    if (!door) put(x, y, z, window ? Blocks.IRON_BARS.defaultBlockState() : worn(Blocks.LIGHT_GRAY_CONCRETE, x, y, z));
                }
                if (hash(x, 5, z) > 0.12f) put(x, 4, z, Blocks.SMOOTH_STONE_SLAB);
            }
        }
        put(2, 1, 2, Blocks.NOTE_BLOCK);
        put(3, 1, 2, Blocks.JUKEBOX);
        put(4, 1, 2, Blocks.REDSTONE_LAMP);
        chest(2, 1, 5, Direction.EAST, loot("radio_tower"));
        for (int[] at : new int[][]{{8, 4}, {4, 9}}) inhabitant(CreatureTypes.RADROACH.get(), at[0], 1, at[1]);
    }

    // Four legs with braces between them, a ladder inside one corner and a platform on top
    private void mastPart(int from, int to, int bottom, int top, boolean platform) {
        for (int y = bottom + 1; y <= top; y++) {
            Block paint = (y / 4) % 2 == 0 ? Blocks.RED_CONCRETE : Blocks.WHITE_CONCRETE;
            for (int x : new int[]{from, to}) {
                for (int z : new int[]{from, to}) put(x, y, z, paint);
            }
            if (y % 4 == 0 && y != top) {
                for (int i = from + 1; i < to; i++) {
                    put(i, y, from, Blocks.IRON_BARS);
                    put(i, y, to, Blocks.IRON_BARS);
                    put(from, y, i, Blocks.IRON_BARS);
                    put(to, y, i, Blocks.IRON_BARS);
                }
            }
        }
        for (int x = from; x <= to && platform; x++) {
            for (int z = from; z <= to; z++) {
                if (x == from && z == from + 1) continue; // the ladder comes up here
                put(x, top, z, Blocks.SMOOTH_STONE);
            }
        }
        ladder(from, bottom + 1, top, from + 1, Direction.SOUTH);
    }

    // ---------------------------------------------------------------- crashed plane

    // Broken in two, with one wing still on
    private void crashedPlane() {
        int middle = size / 2;
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                double away = Math.abs(x - middle) + smooth(x, 1, z, 4) * 4;
                if (away < 7) put(x, 0, z, hash(x, 2, z) < 0.05f ? Blocks.MAGMA_BLOCK : hash(x, 3, z) < 0.5f ? Blocks.BLACKSTONE : Blocks.GRAVEL);
            }
        }
        // Wings and tail first, so the body cuts through them
        for (int out = 3; out <= 15; out++) {
            int front = 9 + out / 3, back = 15 - out / 5;
            for (int z = front; z <= back; z++) {
                if (!isHole(out, 9, z, 0.2f)) put(middle - out, 2, z, out > 13 ? Blocks.RED_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE);
                if (out > 5 && !isHole(out, 10, z, 0.3f)) put(middle + out + 1, out < 9 ? 1 : 0, z + 9, Blocks.LIGHT_GRAY_CONCRETE);
            }
        }
        for (int x : new int[]{middle - 9, middle - 8}) {
            for (int z = 9; z <= 13; z++) put(x, 1, z, z == 9 ? Blocks.POLISHED_BLACKSTONE : Blocks.GRAY_CONCRETE);
        }
        body(middle, 2, 17, 0);
        body(middle + 2, 21, 33, 1);
        for (int y = 6; y <= 11; y++) {
            for (int z = 28 + (y - 6) / 2; z <= 33; z++) put(middle + 2, y, z, y >= 9 ? Blocks.RED_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE);
        }
        for (int out = -6; out <= 6; out++) {
            for (int z = 30; z <= 32; z++) if (Math.abs(out) > 2) put(middle + 2 + out, 5, z, Blocks.LIGHT_GRAY_CONCRETE);
        }

        for (int z = 7; z <= 15; z += 2) {
            for (int side : new int[]{-1, 1}) if (hash(side, 11, z) > 0.3f) stairs(middle + side, 2, z, Blocks.WARPED_STAIRS, Direction.SOUTH);
        }
        chest(middle, 2, 5, Direction.SOUTH, loot("crashed_plane"));
        chest(middle + 2, 2, 31, Direction.NORTH, loot("crashed_plane"));
        chest(middle + 3, 2, 25, Direction.WEST, loot("crashed_plane"));
        for (int[] at : new int[][]{{middle - 5, 19}, {middle + 7, 17}, {middle, 20}, {middle - 6, 27}}) {
            inhabitant(ModEntities.SMART_ZOMBIE.get(), at[0], 1, at[1]);
        }
    }

    // A tube along z, 7 wide, with a floor. The nose narrows to a point.
    private void body(int middleX, int z0, int z1, int part) {
        for (int z = z0; z <= z1; z++) {
            double radius = part == 0 ? Math.min(3.4, 1.4 + (z - z0) * 0.6) : Math.min(3.4, 1.8 + (z1 - z) * 0.4);
            for (int dx = -3; dx <= 3; dx++) {
                for (int dy = -3; dy <= 3; dy++) {
                    double distance = Math.sqrt(dx * dx + dy * dy);
                    if (distance > radius) continue;
                    int x = middleX + dx, y = 3 + dy;
                    if (dy == -2) {
                        put(x, y, z, Blocks.SMOOTH_STONE);
                    } else if (distance > radius - 1) {
                        // Torn open here and there, most of all where it broke
                        int fromBreak = part == 0 ? z1 - z : z - z0;
                        if (dy > -2 && isHole(x, y, z, fromBreak < 3 ? 0.5f : 0.22f)) put(x, y, z, AIR);
                        else if (dy == 1 && z % 2 == 0 && radius > 3) put(x, y, z, Blocks.GRAY_STAINED_GLASS);
                        else if (part == 0 && z - z0 < 5 && z - z0 > 1 && dy == 1) put(x, y, z, Blocks.GRAY_STAINED_GLASS);
                        else put(x, y, z, dy == 0 ? Blocks.RED_CONCRETE : Blocks.WHITE_CONCRETE);
                    } else {
                        put(x, y, z, AIR);
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------- diner

    private void diner() {
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                float wear = hash(x, 1, z);
                if (smooth(x, 2, z, 4) < 0.72f) {
                    put(x, 0, z, wear < 0.1f ? Blocks.COBBLESTONE : z < 9 && x % 5 == 0 && z > 2 ? Blocks.WHITE_CONCRETE : Blocks.GRAY_CONCRETE);
                }
            }
        }
        for (int x = 3; x <= 21; x++) {
            for (int z = 11; z <= 21; z++) {
                boolean wall = x == 3 || x == 21 || z == 11 || z == 21;
                put(x, 0, z, (x + z) % 2 == 0 ? Blocks.WHITE_CONCRETE : Blocks.BLACK_CONCRETE);
                for (int y = 1; y <= 4; y++) {
                    if (!wall || z == 11 && Math.abs(x - 12) <= 0 && y <= 2 || isHole(x, y, z, 0.2f)) continue;
                    boolean window = (y == 2 || y == 3) && z != 21 && x != 3 + 9 && x != 3 && x != 21;
                    if (window) {
                        if (hash(x, y, z) < 0.35f) put(x, y, z, Blocks.GLASS_PANE);
                    } else {
                        put(x, y, z, y == 1 || y == 4 ? Blocks.RED_CONCRETE : Blocks.WHITE_CONCRETE);
                    }
                }
                if (!isHole(x, 5, z, 0.32f)) put(x, 5, z, Blocks.SMOOTH_STONE);
            }
        }
        // Counter with stools, and the kitchen behind it
        for (int x = 6; x <= 19; x++) {
            put(x, 1, 17, Blocks.QUARTZ_BRICKS);
            if (x % 2 == 0) put(x, 1, 15, Blocks.RED_WOOL);
        }
        for (int x = 5; x <= 9; x++) put(x, 1, 20, x % 2 == 0 ? Blocks.SMOKER : Blocks.FURNACE);
        put(11, 1, 20, Blocks.CAULDRON);
        put(18, 1, 20, Blocks.BARREL);
        chest(14, 1, 20, Direction.NORTH, loot("ruined_house"));
        chest(16, 1, 20, Direction.NORTH, loot("ruined_house"));
        // Booths by the windows
        for (int x : new int[]{5, 8, 15, 18}) {
            stairs(x, 1, 12, Blocks.CRIMSON_STAIRS, Direction.WEST);
            put(x + 1, 1, 12, Blocks.SMOOTH_QUARTZ_SLAB);
            stairs(x + 2, 1, 12, Blocks.CRIMSON_STAIRS, Direction.EAST);
        }
        // Sign by the road
        for (int y = 1; y <= 8; y++) put(2, y, 2, Blocks.POLISHED_DEEPSLATE_WALL);
        for (int x = 1; x <= 6; x++) {
            for (int y = 6; y <= 8; y++) if (hash(x, y, 2) > 0.15f) put(x, y, 2, y == 7 && x > 1 && x < 6 ? Blocks.YELLOW_CONCRETE : Blocks.RED_CONCRETE);
        }
        car(11, 2, 0, true, pick(CAR_COLORS));
        car(17, 3, 0, true, pick(CAR_COLORS));
        for (int[] at : new int[][]{{8, 14}, {13, 13}, {17, 18}, {9, 19}, {19, 14}}) inhabitant(CreatureTypes.RADROACH.get(), at[0], 1, at[1]);
    }

    // ---------------------------------------------------------------- broken highway

    private static final int DECK = 9;
    private static final int GAP_START = 20;
    private static final int GAP_END = 30;

    // A raised road whose middle has fallen in. One end of it hangs down to the ground as a ramp.
    private void brokenHighway() {
        int left = size / 2 - 5, right = size / 2 + 5, middle = size / 2;
        for (int z = 0; z < size; z++) {
            for (int x = left; x <= right; x++) {
                float ragged = hash(x, 1, z) * 2.5f;
                boolean ramp = z >= GAP_START && z < GAP_END;
                if (!ramp && z < GAP_END + 3 && z >= GAP_END && ragged > z - GAP_END + 0.5f) continue;
                if (z == 0 && ragged > 1.5f || z == size - 1 && ragged > 1.5f) continue;

                int y = ramp ? DECK - 1 - (z - GAP_START) : DECK;
                if (ramp && (isHole(x, 2, z, 0.2f) || isBuried(x, y, z))) continue;
                boolean edge = x == left || x == right;
                boolean line = x == middle && z % 5 < 3;
                put(x, y, z, edge ? worn(Blocks.STONE_BRICKS, x, y, z) : line ? Blocks.YELLOW_TERRACOTTA.defaultBlockState()
                        : (hash(x, 3, z) < 0.12f ? Blocks.COBBLED_DEEPSLATE : Blocks.GRAY_CONCRETE).defaultBlockState());
                if (ramp) continue;
                put(x, DECK - 1, z, Blocks.SMOOTH_STONE);
                if (edge && hash(x, 4, z) > 0.2f) put(x, DECK + 1, z, Blocks.STONE_BRICK_WALL);
            }
        }
        for (int z : new int[]{4, 14, 35, 43}) {
            for (int x : new int[]{left + 2, right - 2}) {
                for (int dx = 0; dx <= 1; dx++) support(x - dx + (x > middle ? 1 : 0), DECK - 2, z, 30, Blocks.LIGHT_GRAY_CONCRETE);
            }
        }
        // A way up to each side through a hole in the road, as the ramp ends in the air where the land drops away
        for (int z : new int[]{13, 34}) {
            put(left + 2, DECK, z, AIR);
            put(left + 2, DECK - 1, z, AIR);
            for (int y = DECK; y > -piece.kind.depth && !isBuried(left + 2, y, z); y--) ladder(left + 2, y, y, z, Direction.NORTH);
        }
        // Rubble under the gap
        for (int x = left - 2; x <= right + 2; x++) {
            for (int z = GAP_START + 4; z <= GAP_END + 3; z++) {
                int height = Math.round(smooth(x, 5, z, 3) * 4) - 2;
                BlockPos pos = world(x, 0, z);
                if (height <= 0 || !chunk.isInside(pos)) continue;
                int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, pos.getX(), pos.getZ()) - pos.getY();
                for (int y = surface; y < surface + height; y++) {
                    if (y < DECK - 1 - (z - GAP_START) || z >= GAP_END) put(x, y, z, hash(x, y, z) < 0.12f ? WastelandMaterials.SCRAP_HEAP.get() : Blocks.COBBLESTONE);
                }
            }
        }
        car(middle - 4, 3, DECK, true, pick(CAR_COLORS));
        car(middle + 1, 11, DECK, true, pick(CAR_COLORS));
        car(middle - 3, 36, DECK, true, pick(CAR_COLORS));
        chest(middle + 2, DECK + 1, 40, Direction.SOUTH, loot("ruined_city"));
        chest(middle + 3, DECK + 1, 3, Direction.SOUTH, loot("ruined_city"));
        for (int[] at : new int[][]{{middle, 38}, {middle + 2, 34}, {middle, 8}}) inhabitant(CreatureTypes.RAIDER.get(), at[0], DECK + 1, at[1]);
    }

    private boolean isBuried(int x, int y, int z) {
        BlockPos pos = world(x, y, z);
        return !chunk.isInside(pos) || !level.getBlockState(pos).canBeReplaced();
    }
}
