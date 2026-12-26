package net.cozy.nukemod.wasteland.ruins;

import net.cozy.nukemod.creatures.CreatureTypes;
import net.cozy.nukemod.entities.ModEntities;
import net.cozy.nukemod.materials.WastelandMaterials;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** A fenced army base with barracks, a command post, a motor pool and a missile that never left its silo. */
class MilitaryBaseBuilder extends LandmarkBuilder {

    MilitaryBaseBuilder(LandmarkPiece piece, WorldGenLevel level, BoundingBox chunk) {
        super(piece, level, chunk);
    }

    private static final String[] NAMES = {"Fort Ransom", "Camp Dunmore", "Fort Hollis", "Camp Ashby", "Fort Keller", "Camp Redstone"};
    private static final int SILO_X = 35, SILO_Z = 39, SILO_DEPTH = 15;

    @Override
    void build() {
        prepareGround(piece.getBoundingBox());
        ground();
        fence();
        gate();
        tower(2, 2);
        tower(41, 2);
        hut(8, 8, 10);
        hut(8, 22, 10);
        command();
        tank(31, 24);
        truck(38, 24);
        truck(42, 24);
        helipad();
        silo();
        inhabitants();
    }

    // Nothing that dead trees grow on
    private void ground() {
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                float roll = hash(x, 1, z);
                boolean road = x >= 22 && x <= 25 && z <= 44 || z >= 21 && z <= 32 && x > 25 && x < 46;
                put(x, 0, z, road ? (roll < 0.1f ? Blocks.COBBLED_DEEPSLATE : Blocks.GRAY_CONCRETE)
                        : smooth(x, 1, z, 5) < 0.55f ? Blocks.PACKED_MUD : roll < 0.7f ? Blocks.GRAVEL : Blocks.PACKED_MUD);
                put(x, -1, z, Blocks.DIRT); // gravel falls
            }
        }
    }

    private void fence() {
        for (int i = 1; i < size - 1; i++) {
            if (i < 21 || i > 26) fenceColumn(i, 1, i);
            fenceColumn(i, size - 2, i);
            fenceColumn(1, i, i);
            fenceColumn(size - 2, i, i);
        }
    }

    private void fenceColumn(int x, int z, int along) {
        boolean post = along % 6 == 1 || along == size - 2;
        if (!post && isHole(x, 1, z, 0.24f)) return;
        for (int y = 1; y <= 4; y++) {
            if (post) put(x, y, z, Blocks.LIGHT_GRAY_CONCRETE);
            else if (y < 4) put(x, y, z, Blocks.IRON_BARS);
            else if (hash(x, 5, z) < 0.35f) put(x, y, z, Blocks.COBWEB); // barbed wire
        }
    }

    private void gate() {
        for (int x : new int[]{21, 26}) fill(x, 1, 1, x, 6, 1, Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState());
        fill(21, 5, 1, 26, 6, 1, Blocks.GREEN_CONCRETE.defaultBlockState());
        text(23.5, 5, 1, Direction.NORTH, Component.literal(pick(NAMES)).withStyle(ChatFormatting.BOLD).append("\nRestricted area"), 2.4f);
        for (int x = 22; x <= 23; x++) put(x, 1, 2, x == 22 ? Blocks.RED_CONCRETE : Blocks.WHITE_CONCRETE);
        // Guard booth
        for (int x = 28; x <= 31; x++) {
            for (int z = 3; z <= 6; z++) {
                boolean wall = x == 28 || x == 31 || z == 3 || z == 6;
                put(x, 0, z, Blocks.SMOOTH_STONE);
                for (int y = 1; y <= 3 && wall; y++) {
                    if (x == 28 && z == 5 && y < 3) continue;
                    put(x, y, z, y == 2 ? Blocks.GLASS_PANE : Blocks.LIGHT_GRAY_CONCRETE);
                }
                put(x, 4, z, Blocks.SMOOTH_STONE_SLAB);
            }
        }
        // Sandbags
        for (int z : new int[]{4, 5, 6}) put(20, 1, z, Blocks.SANDSTONE_WALL);
        for (int x : new int[]{18, 19}) put(x, 1, 4, Blocks.SANDSTONE_WALL);
        // Flag, or what is left of it
        for (int y = 1; y <= 11; y++) put(19, y, 20, Blocks.IRON_BARS);
        for (int x = 20; x <= 24; x++) {
            for (int y = 9; y <= 11; y++) if (hash(x, y, 20) > (x - 19) * 0.16f) put(x, y, 20, Blocks.GREEN_WOOL);
        }
    }

    // Five by five, with a ladder in the middle of the side that faces the road
    private void tower(int x0, int z0) {
        boolean left = x0 < size / 2;
        int ladder = left ? x0 + 4 : x0;
        for (int x = x0; x <= x0 + 4; x++) {
            for (int z = z0; z <= z0 + 4; z++) {
                boolean edgeX = x == x0 || x == x0 + 4, edgeZ = z == z0 || z == z0 + 4;
                boolean entry = x == ladder && z == z0 + 2;
                if (edgeX && edgeZ) {
                    for (int y = 1; y <= 9; y++) put(x, y, z, Blocks.POLISHED_DEEPSLATE);
                } else {
                    put(x, 6, z, Blocks.SMOOTH_STONE);
                    if ((edgeX || edgeZ) && !entry) put(x, 7, z, Blocks.SANDSTONE_WALL);
                }
                put(x, 10, z, Blocks.SMOOTH_STONE_SLAB);
            }
        }
        for (int y = 1; y < 6; y++) put(ladder, y, z0 + 2, Blocks.POLISHED_DEEPSLATE);
        ladder(ladder + (left ? 1 : -1), 1, 6, z0 + 2, left ? Direction.EAST : Direction.WEST);
        chest(x0 + 2, 7, z0 + 3, Direction.NORTH, loot("military_base"));
    }

    // A round metal hut, 9 wide, with a row of bunks along each side
    private void hut(int middle, int z0, int length) {
        for (int z = z0; z <= z0 + length; z++) {
            boolean end = z == z0 || z == z0 + length;
            for (int dx = -4; dx <= 4; dx++) {
                put(middle + dx, 0, z, Blocks.SMOOTH_STONE);
                for (int y = 1; y <= 5; y++) {
                    double distance = Math.sqrt(dx * dx + y * y);
                    if (distance > 5 || Math.abs(dx) == 4 && y > 3) continue;
                    boolean shell = distance > 3.95;
                    if (shell && !isHole(middle + dx, y, z, 0.16f)) put(middle + dx, y, z, (z - z0) % 3 == 0 ? Blocks.GREEN_TERRACOTTA : Blocks.LIGHT_GRAY_TERRACOTTA);
                    else if (!shell && end && !(z == z0 && Math.abs(dx) <= 1 && y <= 2)) put(middle + dx, y, z, y == 2 && Math.abs(dx) == 2 ? Blocks.IRON_BARS : Blocks.LIGHT_GRAY_CONCRETE);
                }
            }
        }
        for (int z = z0 + 2; z <= z0 + 8; z += 3) {
            bed(middle - 3, 1, z, Direction.SOUTH, Blocks.GREEN_BED);
            bed(middle + 3, 1, z, Direction.SOUTH, Blocks.GREEN_BED);
        }
        chest(middle, 1, z0 + length - 1, Direction.NORTH, loot("military_base"));
        put(middle + 1, 1, z0 + length - 1, Blocks.BARREL);
    }

    // The room at the back is the armory
    private void command() {
        for (int x = 31; x <= 44; x++) {
            for (int z = 9; z <= 19; z++) {
                boolean wall = x == 31 || x == 44 || z == 9 || z == 19;
                boolean inner = x == 39;
                put(x, 0, z, Blocks.POLISHED_ANDESITE);
                for (int y = 1; y <= 4; y++) {
                    if (wall) {
                        boolean door = x == 31 && z >= 13 && z <= 14 && y <= 2;
                        boolean window = y == 2 && x > 32 && x < 38 && x % 2 == 1;
                        if (door || y > 1 && isHole(x, y, z, 0.13f)) continue;
                        put(x, y, z, window ? Blocks.IRON_BARS.defaultBlockState() : worn(Blocks.LIGHT_GRAY_CONCRETE, x, y, z));
                    } else if (inner && !(z == 14 && y <= 2)) {
                        put(x, y, z, z > 10 && z < 18 && y == 2 ? Blocks.IRON_BARS : Blocks.SMOOTH_STONE);
                    }
                }
                if (!isHole(x, 5, z, 0.2f)) put(x, 5, z, Blocks.SMOOTH_STONE);
            }
        }
        text(31, 3, 14, Direction.WEST, Component.literal("Command").withStyle(ChatFormatting.BOLD), 2.6f);
        // A table with a map, and radios
        for (int x = 34; x <= 36; x++) put(x, 1, 14, x == 35 ? Blocks.CARTOGRAPHY_TABLE : Blocks.DARK_OAK_SLAB);
        for (int x = 33; x <= 37; x++) put(x, 1, 10, x % 2 == 0 ? Blocks.NOTE_BLOCK : Blocks.JUKEBOX);
        put(36, 2, 10, WastelandMaterials.TRINITITE_LAMP.get());
        for (int z : new int[]{10, 12}) chest(43, 1, z, Direction.WEST, loot("military_base"));
        chest(43, 1, 17, Direction.WEST, loot("military_base"));
        put(41, 1, 18, Blocks.TNT);
        put(42, 1, 18, Blocks.TNT);
        put(41, 1, 10, Blocks.SMITHING_TABLE);
        for (int z = 13; z <= 15; z++) put(43, 0, z, z == 14 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE);
        wreckedSuit(43, 1, 14, Direction.WEST);
        // Radar dish
        for (int y = 6; y <= 8; y++) put(37, y, 14, Blocks.POLISHED_DEEPSLATE);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                int distance = dx * dx + dy * dy;
                if (distance <= 5 && hash(dx, dy, 61) > 0.1f) put(37 + dx, 10 + dy, distance > 2 ? 12 : 13, Blocks.WHITE_CONCRETE);
            }
        }
        put(37, 9, 14, Blocks.POLISHED_DEEPSLATE);
        put(37, 10, 14, Blocks.POLISHED_DEEPSLATE);
    }

    // 5 wide and 7 long. The gun points at the gate.
    private void tank(int x0, int z0) {
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 7; z++) {
                boolean track = x == 0 || x == 4;
                put(x0 + x, 1, z0 + z, track ? Blocks.POLISHED_BLACKSTONE : Blocks.GREEN_TERRACOTTA);
                put(x0 + x, 2, z0 + z, hash(x0 + x, 70, z0 + z) < 0.1f ? WastelandMaterials.SCRAP_HEAP.get() : Blocks.GREEN_TERRACOTTA);
                if (!track && z >= 2 && z <= 5) put(x0 + x, 3, z0 + z, Blocks.GREEN_CONCRETE);
            }
        }
        for (int z = -2; z < 2; z++) put(x0 + 2, 3, z0 + z, Blocks.POLISHED_DEEPSLATE_WALL);
        put(x0 + 2, 4, z0 + 4, Blocks.IRON_TRAPDOOR);
    }

    private void truck(int x0, int z0) {
        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 7; z++) {
                boolean wheel = x != 1 && (z == 1 || z == 4 || z == 5);
                put(x0 + x, 1, z0 + z, wheel ? Blocks.COAL_BLOCK : Blocks.GREEN_TERRACOTTA);
                if (z == 1 || z == 2) put(x0 + x, 2, z0 + z, z == 1 ? Blocks.GRAY_STAINED_GLASS : Blocks.GREEN_TERRACOTTA);
                if (z == 2) put(x0 + x, 3, z0 + z, Blocks.GREEN_TERRACOTTA);
                if (z > 2 && hash(x0 + x, 71, z0 + z) > 0.2f) put(x0 + x, 3, z0 + z, Blocks.GREEN_WOOL);
            }
        }
        put(x0 + 1, 2, z0 + 4, Blocks.BARREL);
    }

    private void helipad() {
        int cx = 10, cz = 40;
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                double distance = Math.sqrt(dx * dx + dz * dz);
                if (distance > 5.4) continue;
                boolean letter = Math.abs(dx) == 2 && Math.abs(dz) <= 2 || dz == 0 && Math.abs(dx) < 2;
                put(cx + dx, 0, cz + dz, distance > 4.4 ? Blocks.YELLOW_CONCRETE : letter ? Blocks.WHITE_CONCRETE : Blocks.GRAY_CONCRETE);
            }
        }
        // The helicopter came down next to it
        for (int z = 0; z < 5; z++) {
            for (int x = 0; x < 3; x++) {
                put(16 + x, 1, 36 + z, Blocks.GREEN_TERRACOTTA);
                boolean glass = z <= 1;
                if (hash(x, 72, z) > 0.2f) put(16 + x, 2, 36 + z, glass ? Blocks.GRAY_STAINED_GLASS : Blocks.GREEN_CONCRETE);
            }
        }
        for (int z = 41; z <= 44; z++) put(17, 2, z, Blocks.GREEN_TERRACOTTA);
        put(17, 3, 44, Blocks.GREEN_TERRACOTTA);
        put(17, 3, 38, Blocks.POLISHED_DEEPSLATE);
        for (int i = -4; i <= 4; i++) if (i < 2) put(17 + i, 4, 38, Blocks.POLISHED_DEEPSLATE_SLAB);
        for (int i = -3; i <= 3; i++) if (i != 0) put(17, 4, 38 + i, Blocks.POLISHED_DEEPSLATE_SLAB);
        put(14, 1, 43, Blocks.CAMPFIRE);
    }

    // A round shaft with a missile in it, and a ladder down the side
    private void silo() {
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                double distance = Math.sqrt(dx * dx + dz * dz);
                int x = SILO_X + dx, z = SILO_Z + dz;
                if (distance > 6.4) continue;
                boolean inside = distance < 4.6;
                boolean way = dx == 0 && dz == -4;
                for (int y = -SILO_DEPTH - 1; y <= 0; y++) {
                    if (inside && y > -SILO_DEPTH) put(x, y, z, y == -8 && distance > 2.9 && !way ? Blocks.SMOOTH_STONE.defaultBlockState() : AIR);
                    else if (y == 0) put(x, y, z, Math.floorMod(dx + dz, 4) < 2 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE);
                    else if (distance < 5.7) put(x, y, z, y % 5 == 0 && !inside ? Blocks.POLISHED_DEEPSLATE.defaultBlockState() : worn(Blocks.LIGHT_GRAY_CONCRETE, x, y, z));
                }
                // The missile
                if (distance < 1.1) {
                    for (int y = -SILO_DEPTH + 1; y <= 2; y++) {
                        put(x, y, z, y <= -13 ? Blocks.POLISHED_DEEPSLATE : y == -5 || y == 1 ? Blocks.RED_CONCRETE : Blocks.WHITE_CONCRETE);
                    }
                    if (distance == 0) for (int y = 3; y <= 4; y++) put(x, y, z, y == 3 ? Blocks.RED_CONCRETE : Blocks.LIGHTNING_ROD);
                } else if (distance == 2 && !way) {
                    for (int y = -SILO_DEPTH + 1; y <= -12; y++) put(x, y, z, Blocks.RED_CONCRETE);
                }
            }
        }
        ladder(SILO_X, -SILO_DEPTH + 1, 0, SILO_Z - 4, Direction.SOUTH);
        for (int[] at : new int[][]{{3, 3}, {-3, -3}}) {
            put(SILO_X + at[0], -SILO_DEPTH + 1, SILO_Z + at[1], WastelandMaterials.TRINITITE_LAMP.get());
            put(SILO_X + at[0], -7, SILO_Z + at[1], WastelandMaterials.TRINITITE_LAMP.get());
        }
        chest(SILO_X, -SILO_DEPTH + 1, SILO_Z + 4, Direction.NORTH, loot("missile_silo"));
        chest(SILO_X + 4, -7, SILO_Z, Direction.WEST, loot("military_base"));
        text(SILO_X, 1, SILO_Z - 1, Direction.NORTH, Component.literal("DO NOT\nTOUCH").withStyle(ChatFormatting.DARK_GRAY), 0.9f);
    }

    // Raiders or super mutants moved in, or the soldiers never left
    private void inhabitants() {
        int[][] posts = {{23, 10}, {20, 15}, {8, 11}, {8, 26}, {35, 12}, {36, 17}, {28, 29}, {26, 38}};
        int owners = random.nextInt(3);
        if (owners == 0) {
            for (int i = 0; i < 6; i++) inhabitant(CreatureTypes.SUPER_MUTANT.get(), posts[i][0], 1, posts[i][1]);
            inhabitant(CreatureTypes.MUTANT_BOMBER.get(), posts[6][0], 1, posts[6][1]);
        } else if (owners == 1) {
            for (int[] at : posts) inhabitant(CreatureTypes.RAIDER.get(), at[0], 1, at[1]);
            for (int x : new int[]{4, 43}) inhabitant(CreatureTypes.RAIDER.get(), x, 7, 4);
        } else {
            for (int[] at : posts) {
                inhabitant(ModEntities.SMART_ZOMBIE.get(), at[0], 1, at[1], soldier -> {
                    soldier.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                    soldier.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.CHAINMAIL_CHESTPLATE));
                });
            }
        }
        inhabitant(CreatureTypes.GLOWING_ONE.get(), SILO_X - 3, -SILO_DEPTH + 1, SILO_Z);
    }
}
