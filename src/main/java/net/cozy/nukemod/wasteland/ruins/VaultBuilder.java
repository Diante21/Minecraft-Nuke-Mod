package net.cozy.nukemod.wasteland.ruins;

import net.cozy.nukemod.creatures.CreatureTypes;
import net.cozy.nukemod.entities.ModEntities;
import net.cozy.nukemod.materials.WastelandMaterials;
import net.cozy.nukemod.reactor.ReactorTypes;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * An underground shelter: a small concrete entrance, a winding staircase down, a big round door and
 * then a hall with rooms around it. What happened to the people inside is different every time.
 */
class VaultBuilder extends LandmarkBuilder {

    /** From the surface down to the vault's floor. The staircase only lines up with both doors at 22, 38 and so on. */
    static final int DEPTH = 22;
    // The middle of the staircase
    static final int DOOR_X = 22;
    static final int DOOR_Z = 8;

    private enum Fate {
        /** The lights are still on and hardly anything got in. */
        POWERED,
        /** Dark, and full of ghouls. */
        OVERRUN,
        /** Raiders moved in. */
        RAIDERS
    }

    private static final int HALL_HEIGHT = 8;
    private static final int ROOM_HEIGHT = 4;

    private final Fate fate;

    VaultBuilder(LandmarkPiece piece, WorldGenLevel level, BoundingBox chunk) {
        super(piece, level, chunk);
        int roll = random.nextInt(100);
        fate = roll < 40 ? Fate.POWERED : roll < 75 ? Fate.OVERRUN : Fate.RAIDERS;
    }

    // Heights inside the vault are counted from its floor
    private void in(int x, int y, int z, BlockState state) {
        put(x, y - DEPTH, z, state);
    }

    private void in(int x, int y, int z, Block block) {
        put(x, y - DEPTH, z, block);
    }

    @Override
    void build() {
        room(18, 13, 26, 17, 7);            // airlock
        room(11, 19, 33, 35, HALL_HEIGHT);  // hall
        room(1, 19, 9, 26, ROOM_HEIGHT);    // beds
        room(1, 28, 9, 35, ROOM_HEIGHT);    // clinic
        room(35, 19, 43, 26, ROOM_HEIGHT);  // canteen
        room(35, 28, 43, 35, ROOM_HEIGHT);  // armory
        room(11, 37, 21, 44, 6);            // reactor
        room(23, 37, 33, 44, ROOM_HEIGHT);  // overseer
        staircase();
        entrance();

        doorway(10, 22, 10, 23);
        doorway(10, 31, 10, 32);
        doorway(34, 22, 34, 23);
        doorway(34, 31, 34, 32);
        doorway(15, 36, 16, 36);
        vaultDoor();

        hall();
        beds();
        clinic();
        canteen();
        armory();
        reactor();
        overseer();
        mess();
        inhabitants();
    }

    // ---------------------------------------------------------------- walls

    private void room(int x0, int z0, int x1, int z1, int height) {
        for (int x = x0 - 1; x <= x1 + 1; x++) {
            for (int z = z0 - 1; z <= z1 + 1; z++) {
                boolean wall = x < x0 || x > x1 || z < z0 || z > z1;
                in(x, 0, z, floor(x, z));
                for (int y = 1; y <= height; y++) {
                    if (wall) in(x, y, z, wall(x, y, z));
                    else in(x, y, z, AIR);
                }
                boolean lamp = !wall && (x - x0) % 5 == 2 && (z - z0) % 5 == 2;
                in(x, height + 1, z, lamp ? lamp(x, z) : Blocks.LIGHT_GRAY_CONCRETE);
            }
        }
    }

    private Block floor(int x, int z) {
        if (isRuined(x, 0, z)) return Blocks.COBBLED_DEEPSLATE;
        return hash(x, 0, z) < 0.3f ? Blocks.ANDESITE : Blocks.POLISHED_ANDESITE;
    }

    // Gray, with a blue and a yellow stripe
    private Block wall(int x, int y, int z) {
        if (isRuined(x, y, z)) return hash(x, y, z) < 0.5f ? Blocks.CRACKED_DEEPSLATE_BRICKS : Blocks.COBBLED_DEEPSLATE;
        return y == 1 ? Blocks.GRAY_CONCRETE : y == 2 ? Blocks.BLUE_CONCRETE : y == 3 ? Blocks.YELLOW_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE;
    }

    private Block lamp(int x, int z) {
        float works = fate == Fate.POWERED ? 0.9f : fate == Fate.RAIDERS ? 0.35f : 0.06f;
        return hash(x, 60, z) < works ? Blocks.SEA_LANTERN : Blocks.REDSTONE_LAMP;
    }

    private boolean isRuined(int x, int y, int z) {
        return isHole(x, y, z, fate == Fate.POWERED ? 0.12f : 0.3f);
    }

    private void doorway(int x0, int z0, int x1, int z1) {
        fill(x0, 1 - DEPTH, z0, x1, 3 - DEPTH, z1, AIR);
    }

    // ---------------------------------------------------------------- way in

    // Sixteen steps make one turn around a solid middle. Each is one block higher than the last.
    private void staircase() {
        int x0 = DOOR_X - 2, z0 = DOOR_Z - 2;
        for (int x = x0 - 1; x <= x0 + 5; x++) {
            for (int z = z0 - 1; z <= z0 + 5; z++) {
                boolean wall = x < x0 || x > x0 + 4 || z < z0 || z > z0 + 4;
                boolean core = Math.abs(x - DOOR_X) <= 1 && Math.abs(z - DOOR_Z) <= 1;
                put(x, -DEPTH, z, Blocks.POLISHED_DEEPSLATE);
                for (int y = 1 - DEPTH; y <= 0; y++) {
                    if (wall) put(x, y, z, hash(x, y, z) < 0.15f ? Blocks.CRACKED_DEEPSLATE_BRICKS : Blocks.DEEPSLATE_BRICKS);
                    else if (core) put(x, y, z, Blocks.POLISHED_DEEPSLATE);
                    else put(x, y, z, AIR);
                }
            }
        }
        for (int i = 0; i < DEPTH; i++) {
            int[] step = ring(12 + i);
            int[] next = ring(13 + i);
            Direction up = Direction.fromDelta(next[0] - step[0], 0, next[1] - step[1]);
            stairs(x0 + step[0], 1 - DEPTH + i, z0 + step[1], Blocks.STONE_BRICK_STAIRS, up);
        }
        // Lights in the middle of each side, going round with the stairs
        for (int i = 0; i < DEPTH - 3; i += 4) {
            int[] step = ring(14 + i);
            int x = DOOR_X + Integer.signum(step[0] - 2), z = DOOR_Z + Integer.signum(step[1] - 2);
            put(x, 5 - DEPTH + i, z, fate == Fate.OVERRUN && hash(x, i, z) < 0.6f ? Blocks.REDSTONE_LAMP : Blocks.SEA_LANTERN);
        }
        // The landing at the top
        for (int i = 2; i <= 4; i++) put(x0 + i, 0, z0, Blocks.POLISHED_DEEPSLATE);
        // Into the airlock
        fill(DOOR_X - 1, 1 - DEPTH, z0 + 5, DOOR_X + 1, 3 - DEPTH, z0 + 6, AIR);
    }

    // The cells around the edge of a 5 by 5 square, starting in a corner
    private static int[] ring(int index) {
        int i = Math.floorMod(index, 16);
        if (i < 4) return new int[]{i, 0};
        if (i < 8) return new int[]{4, i - 4};
        if (i < 12) return new int[]{12 - i, 4};
        return new int[]{0, 16 - i};
    }

    // A concrete hut over the stairs
    private void entrance() {
        int x0 = DOOR_X - 3, x1 = DOOR_X + 3, z0 = DOOR_Z - 3, z1 = DOOR_Z + 3;
        // Clear the ground around it
        for (int x = x0 - 3; x <= x1 + 3; x++) {
            for (int z = 0; z <= z1 + 2; z++) {
                for (int y = 1; y <= 8; y++) put(x, y, z, AIR);
                if (z < z0) {
                    put(x, 0, z, Math.abs(x - DOOR_X) <= 1 ? Blocks.GRAVEL : Blocks.COARSE_DIRT);
                    support(x, -1, z, 10, Blocks.DIRT);
                }
            }
        }
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean wall = x == x0 || x == x1 || z == z0 || z == z1;
                for (int y = 1; y <= 4 && wall; y++) {
                    if (z == z0 && Math.abs(x - DOOR_X) <= 1 && y <= 3) {
                        boolean frame = y == 3 || x != DOOR_X;
                        if (frame) put(x, y, z, (x + y) % 2 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE);
                    } else {
                        put(x, y, z, worn(Blocks.GRAY_CONCRETE, x, y, z));
                    }
                }
                put(x, 5, z, Blocks.SMOOTH_STONE);
            }
        }
        put(DOOR_X, 4, z0 + 1, Blocks.SEA_LANTERN);
        // Warning posts beside the path
        for (int x : new int[]{DOOR_X - 2, DOOR_X + 2}) {
            put(x, 1, 1, Blocks.POLISHED_DEEPSLATE_WALL);
            put(x, 2, 1, Blocks.YELLOW_CONCRETE);
        }
    }

    // Round, with yellow teeth. The door itself has been rolled to the side.
    private void vaultDoor() {
        int middleY = 4, wallZ = 18, asideX = DOOR_X - 7;
        for (int dx = -5; dx <= 5; dx++) {
            for (int dy = -3; dy <= 4; dy++) {
                int d = dx * dx + dy * dy;
                if (d <= 11) {
                    in(DOOR_X + dx, middleY + dy, wallZ, AIR);
                    boolean spoke = dx == 0 || dy == 0;
                    in(asideX + dx, middleY + dy, wallZ + 2, d <= 1 ? Blocks.YELLOW_CONCRETE
                            : spoke ? Blocks.POLISHED_BLACKSTONE : Blocks.POLISHED_DEEPSLATE);
                } else if (d <= 20 && dy < 4) {
                    in(DOOR_X + dx, middleY + dy, wallZ, (dx + dy) % 2 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.POLISHED_DEEPSLATE);
                }
            }
        }
    }

    // ---------------------------------------------------------------- rooms

    private void hall() {
        for (int x : new int[]{16, 28}) {
            for (int z : new int[]{24, 31}) {
                for (int y = 1; y <= HALL_HEIGHT; y++) in(x, y, z, y == 4 ? Blocks.YELLOW_CONCRETE : y == 5 ? lamp(x, z) : Blocks.POLISHED_DEEPSLATE);
            }
        }
        // A tree, which only survived where the lights stayed on. Azalea, as oak leaves look dead in the wasteland.
        boolean alive = fate == Fate.POWERED;
        for (int x = 20; x <= 24; x++) {
            for (int z = 25; z <= 29; z++) {
                boolean edge = x == 20 || x == 24 || z == 25 || z == 29;
                in(x, 1, z, edge ? Blocks.STONE_BRICKS : alive ? Blocks.MOSS_BLOCK : Blocks.COARSE_DIRT);
                if (!edge && hash(x, 61, z) < 0.35f) in(x, 2, z, alive ? Blocks.AZALEA : Blocks.DEAD_BUSH);
            }
        }
        for (int y = 2; y <= 6; y++) in(22, y, 27, Blocks.OAK_LOG);
        for (int dx = -2; dx <= 2 && alive; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int y = 5; y <= 7; y++) {
                    if (dx == 0 && dz == 0 && y < 7 || Math.abs(dx) + Math.abs(dz) + Math.max(0, y - 6) > 3) continue;
                    in(22 + dx, y, 27 + dz, Blocks.AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
                }
            }
        }
        // Benches around it
        for (int x = 21; x <= 23; x++) {
            stairs(x, 1 - DEPTH, 23, Blocks.DARK_OAK_STAIRS, Direction.SOUTH);
            stairs(x, 1 - DEPTH, 31, Blocks.DARK_OAK_STAIRS, Direction.NORTH);
        }
    }

    private void beds() {
        for (int x = 1; x <= 9; x += 2) {
            bed(x, 1 - DEPTH, 25, Direction.SOUTH, Blocks.BLUE_BED);
            if (x < 9) in(x + 1, 1, 26, Blocks.BARREL);
        }
        for (int x = 1; x <= 5; x += 2) bed(x, 1 - DEPTH, 20, Direction.NORTH, Blocks.BLUE_BED);
        chest(8, 1 - DEPTH, 19, Direction.SOUTH, loot("vault_supplies"));
    }

    private void clinic() {
        for (int z = 29; z <= 35; z += 3) bed(2, 1 - DEPTH, z, Direction.WEST, Blocks.WHITE_BED);
        in(5, 1, 35, Blocks.BREWING_STAND);
        in(6, 1, 35, Blocks.CAULDRON);
        for (int x = 7; x <= 9; x++) in(x, 1, 35, Blocks.SMOOTH_QUARTZ_SLAB);
        chest(8, 1 - DEPTH, 28, Direction.SOUTH, loot("vault_supplies"));
    }

    private void canteen() {
        for (int x : new int[]{37, 41}) {
            in(x, 1, 21, Blocks.DARK_OAK_FENCE);
            in(x, 2, 21, Blocks.DARK_OAK_PRESSURE_PLATE);
            stairs(x - 1, 1 - DEPTH, 21, Blocks.DARK_OAK_STAIRS, Direction.WEST);
            stairs(x + 1, 1 - DEPTH, 21, Blocks.DARK_OAK_STAIRS, Direction.EAST);
        }
        // An indoor garden, dead without its lights
        boolean alive = fate == Fate.POWERED;
        for (int x = 36; x <= 42; x++) {
            for (int z = 24; z <= 26; z++) {
                if (z == 25) {
                    in(x, 0, z, alive ? Blocks.WATER : Blocks.COARSE_DIRT);
                } else {
                    in(x, 0, z, alive ? Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7) : Blocks.COARSE_DIRT.defaultBlockState());
                    if (alive) in(x, 1, z, (z == 24 ? Blocks.CARROTS : Blocks.POTATOES).defaultBlockState()
                            .setValue(CropBlock.AGE, 3 + (int) (hash(x, 62, z) * 5)));
                }
                if (alive) in(x, ROOM_HEIGHT + 1, z, x % 2 == 0 ? Blocks.SEA_LANTERN : Blocks.LIGHT_GRAY_CONCRETE);
            }
        }
        in(43, 1, 19, Blocks.SMOKER);
        in(43, 1, 20, Blocks.CRAFTING_TABLE);
        chest(35, 1 - DEPTH, 19, Direction.SOUTH, loot("vault_supplies"));
    }

    private void armory() {
        for (int z = 28; z <= 35; z++) {
            if (z != 31 && z != 32) for (int y = 1; y <= 3; y++) in(39, y, z, Blocks.IRON_BARS);
        }
        chest(43, 1 - DEPTH, 30, Direction.WEST, loot("vault_armory"));
        chest(43, 1 - DEPTH, 33, Direction.WEST, loot("vault_armory"));
        in(41, 1, 28, Blocks.SMITHING_TABLE);
        in(42, 1, 28, Blocks.GRINDSTONE.defaultBlockState().setValue(net.minecraft.world.level.block.GrindstoneBlock.FACE, AttachFace.FLOOR));
        in(36, 1, 28, Blocks.TARGET);
        in(41, 1, 35, Blocks.BARREL);
        in(42, 1, 35, Blocks.BARREL);
    }

    // A breeder reactor behind a lead screen, switched off and empty
    private void reactor() {
        for (int x = 13; x <= 19; x++) {
            for (int z = 40; z <= 44; z++) in(x, 0, z, (x + z) % 2 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE);
        }
        in(16, 1, 43, ReactorTypes.REACTOR.get());
        for (int x = 15; x <= 17; x++) {
            for (int y = 1; y <= 2; y++) in(x, y, 40, WastelandMaterials.LEAD_BLOCK.get());
        }
        for (int x : new int[]{12, 20}) {
            for (int y = 1; y <= 6; y++) in(x, y, 43, Blocks.CUT_COPPER);
            in(x, 1, 41, Blocks.CAULDRON);
        }
    }

    // Behind an iron door, with the best loot
    private void overseer() {
        for (int x = 25; x <= 31; x++) {
            for (int z = 39; z <= 43; z++) in(x, 1, z, Blocks.BLUE_CARPET);
        }
        for (int x = 23; x <= 33; x++) {
            if (x % 3 != 1) for (int y = 1; y <= 2; y++) in(x, y, 44, Blocks.BOOKSHELF);
        }
        for (int x = 27; x <= 29; x++) in(x, 1, 41, Blocks.DARK_OAK_PLANKS);
        in(27, 2, 41, Blocks.LANTERN);
        stairs(28, 1 - DEPTH, 42, Blocks.DARK_OAK_STAIRS, Direction.SOUTH);
        chest(28, 1 - DEPTH, 44, Direction.NORTH, loot("vault_overseer"));

        BlockState door = Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH);
        in(28, 1, 36, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        in(28, 2, 36, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        BlockState button = Blocks.STONE_BUTTON.defaultBlockState().setValue(ButtonBlock.FACE, AttachFace.WALL);
        in(29, 2, 35, button.setValue(ButtonBlock.FACING, Direction.NORTH));
        in(29, 2, 37, button.setValue(ButtonBlock.FACING, Direction.SOUTH));
    }

    // Cobwebs anywhere, and rubble and bones in the hall, where they can't block the way to a room
    private void mess() {
        float amount = fate == Fate.POWERED ? 0.02f : 0.09f;
        for (int x = 1; x <= 43; x++) {
            for (int z = 13; z <= 44; z++) {
                float roll = hash(x, 63, z);
                if (roll > amount) continue;
                var pos = world(x, 1 - DEPTH, z);
                if (!chunk.isInside(pos) || !level.getBlockState(pos).isAir() || !level.getBlockState(pos.below()).isSolidRender(level, pos.below())) continue;
                boolean inHall = x > 12 && x < 32 && z > 20 && z < 34;
                float kind = inHall ? roll / amount : 0;
                in(x, 1, z, kind < 0.35f ? Blocks.COBWEB : kind < 0.65f ? Blocks.COBBLED_DEEPSLATE_SLAB
                        : kind < 0.8f ? Blocks.SKELETON_SKULL : kind < 0.9f ? Blocks.BARREL : WastelandMaterials.SCRAP_HEAP.get());
            }
        }
    }

    private void inhabitants() {
        int floor = 1 - DEPTH;
        switch (fate) {
            case POWERED -> {
                for (int[] at : new int[][]{{6, 23}, {7, 31}, {13, 39}}) inhabitant(CreatureTypes.RADROACH.get(), at[0], floor, at[1]);
            }
            case OVERRUN -> {
                for (int[] at : new int[][]{{18, 21}, {26, 22}, {13, 28}, {31, 28}, {18, 33}, {26, 34}, {6, 22}, {5, 31}, {38, 23}, {37, 31}}) {
                    inhabitant(ModEntities.SMART_ZOMBIE.get(), at[0], floor, at[1]);
                }
                inhabitant(CreatureTypes.GLOWING_ONE.get(), 18, floor, 38);
            }
            case RAIDERS -> {
                for (int[] at : new int[][]{{18, 22}, {26, 22}, {14, 30}, {30, 30}, {37, 31}, {30, 38}}) {
                    inhabitant(CreatureTypes.RAIDER.get(), at[0], floor, at[1]);
                }
                in(18, 1, 28, Blocks.CAMPFIRE);
                chest(13, floor, 34, Direction.NORTH, loot("raider_camp"));
            }
        }
    }
}
