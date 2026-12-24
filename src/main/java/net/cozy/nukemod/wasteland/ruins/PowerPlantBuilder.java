package net.cozy.nukemod.wasteland.ruins;

import net.cozy.nukemod.block.UraniumBlocks;
import net.cozy.nukemod.creatures.CreatureTypes;
import net.cozy.nukemod.entities.ModEntities;
import net.cozy.nukemod.materials.WastelandMaterials;
import net.cozy.nukemod.wasteland.regions.RegionBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** A nuclear power plant after the worst day it ever had. One cooling tower still stands, and the core lies open. */
class PowerPlantBuilder extends LandmarkBuilder {

    PowerPlantBuilder(LandmarkPiece piece, WorldGenLevel level, BoundingBox chunk) {
        super(piece, level, chunk);
    }

    private static final int CORE_X = 14, CORE_Z = 14; // middle of the reactor building
    private static final int WALL = 9;                 // its height, below the dome
    private static final int PIT = 5;                  // how deep the core has sunk

    @Override
    void build() {
        prepareGround(piece.getBoundingBox());
        ground();
        coolingTower(11, 36, false);
        coolingTower(36, 36, true);
        reactor();
        turbineHall();
        controlRoom();
        yard();
        inhabitants();
    }

    // Nothing that dead trees grow on
    private void ground() {
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                float roll = hash(x, 1, z);
                double away = Math.hypot(x - CORE_X, z - CORE_Z) + roll * 5;
                put(x, 0, z, away < 15 ? (roll < 0.06f ? Blocks.MAGMA_BLOCK : roll < 0.5f ? Blocks.BLACKSTONE : Blocks.TUFF)
                        : smooth(x, 1, z, 5) < 0.55f ? (roll < 0.12f ? Blocks.COBBLED_DEEPSLATE : Blocks.GRAY_CONCRETE)
                        : roll < 0.6f ? Blocks.GRAVEL : Blocks.PACKED_MUD);
                put(x, -1, z, Blocks.DIRT); // gravel falls
            }
        }
        for (int x = 1; x < size - 1; x++) {
            boolean post = x % 6 == 1;
            if (x >= 21 && x <= 26 || !post && isHole(x, 1, 1, 0.3f)) continue;
            for (int y = 1; y <= 3; y++) put(x, y, 1, post ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.IRON_BARS);
        }
        for (int x : new int[]{20, 27}) fill(x, 1, 1, x, 6, 1, Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState());
        fill(20, 5, 1, 27, 6, 1, Blocks.YELLOW_CONCRETE.defaultBlockState());
        text(23.5, 5, 1, Direction.NORTH, Component.literal(pick(NAMES)).withStyle(ChatFormatting.BLACK, ChatFormatting.BOLD)
                .append("\nNuclear Power Station"), 2.3f);
    }

    private static final String[] NAMES = {"Mill Creek", "Three Rivers", "Granite Bay", "Lake Morrow", "Pine Hollow", "Cedar Point"};

    // It stands on legs and gets narrower towards the top. There is water in the bottom of it.
    private void coolingTower(int cx, int cz, boolean broken) {
        for (int dx = -9; dx <= 9; dx++) {
            for (int dz = -9; dz <= 9; dz++) {
                double distance = Math.sqrt(dx * dx + dz * dz);
                if (distance > 9.5) continue;
                int x = cx + dx, z = cz + dz;
                boolean basin = distance < 7;
                put(x, 0, z, basin && !broken ? Blocks.WATER : Blocks.SMOOTH_STONE);
                put(x, -1, z, Blocks.SMOOTH_STONE);
                double angle = Math.atan2(dz, dx);
                double top = broken ? 6 + 5 * Math.sin(angle * 2 + 1) + smooth(x, 3, z, 3) * 7 : 28;
                for (int y = 1; y <= top; y++) {
                    double narrow = 1 - Math.min(y, 21) / 21.0;
                    double radius = 5.6 + 3.4 * narrow * narrow + (y > 24 ? 0.5 : 0);
                    if (distance > radius + 0.5 || distance <= radius - 0.75) continue;
                    if (y <= 3 && Math.floorMod((int) Math.floor(angle * 10 / Math.PI), 2) == 0) continue;
                    if (y > 3 && isHole(x, y, z, broken ? 0.18f : 0.07f)) continue;
                    put(x, y, z, y == 24 || y == 25 ? Blocks.RED_CONCRETE.defaultBlockState() : hash(x, y, z) < 0.3f ? Blocks.WHITE_CONCRETE.defaultBlockState()
                            : worn(Blocks.LIGHT_GRAY_CONCRETE, x, y, z));
                }
                if (broken && distance < 8) {
                    int height = Math.round(smooth(x, 4, z, 3) * 5) - 2;
                    if (dx == 0 && dz == 0 || dx == 0 && dz == -1) height = 0;
                    for (int y = 1; y <= height; y++) put(x, y, z, hash(x, y + 9, z) < 0.15f ? WastelandMaterials.SCRAP_HEAP.get() : Blocks.COBBLESTONE);
                }
            }
        }
        if (broken) chest(cx, 1, cz, Direction.NORTH, loot("power_plant"));
    }

    // ---------------------------------------------------------------- reactor

    // A round building with a dome that blew open on one side, and a pit where the core melted through the floor
    private void reactor() {
        for (int dx = -10; dx <= 10; dx++) {
            for (int dz = -10; dz <= 10; dz++) {
                double distance = Math.sqrt(dx * dx + dz * dz);
                if (distance > 9.6) continue;
                int x = CORE_X + dx, z = CORE_Z + dz;
                if (distance > 6.7) put(x, 0, z, hash(x, 6, z) < 0.25f ? Blocks.BLACKSTONE : Blocks.SMOOTH_STONE);
                else pit(x, z, distance);

                for (int y = 1; y <= WALL + 10; y++) {
                    double up = Math.max(0, y - WALL);
                    double fromMiddle = Math.sqrt(distance * distance + up * up);
                    if (fromMiddle > 9.6 || fromMiddle <= 8.6) continue;
                    if (dz < 0 && Math.abs(dx) <= 1 && y <= 3) continue; // the way in
                    double fromBlast = Math.sqrt((dx - 3) * (dx - 3) + (y - 17) * (y - 17) + (dz - 2) * (dz - 2));
                    if (fromBlast < 8 + smooth(x, y, z, 2) * 3 || y > 3 && isHole(x, y, z, 0.1f)) continue;
                    put(x, y, z, y == 5 ? Blocks.YELLOW_CONCRETE.defaultBlockState() : fromBlast < 11.5 && hash(x, y, z) < 0.6f ? Blocks.BLACKSTONE.defaultBlockState()
                            : worn(Blocks.LIGHT_GRAY_CONCRETE, x, y, z));
                }
            }
        }
        for (int x : new int[]{CORE_X - 2, CORE_X + 2}) {
            for (int y = 1; y <= 4; y++) put(x, y, CORE_Z - 10, y % 2 == 0 ? Blocks.BLACK_CONCRETE : Blocks.YELLOW_CONCRETE);
        }
        for (int x = CORE_X - 2; x <= CORE_X + 2; x++) put(x, 4, CORE_Z - 10, Blocks.YELLOW_CONCRETE);
        text(CORE_X, 4, CORE_Z - 10, Direction.NORTH, Component.literal("Danger: Reactor").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD), 2);

        ladder(CORE_X, -PIT + 1, 0, CORE_Z - 5, Direction.SOUTH);
        chest(CORE_X, -PIT + 1, CORE_Z + 4, Direction.NORTH, loot("reactor_core"));
        // The smoke rises out of the hole in the dome
        put(CORE_X + 1, -PIT + 1, CORE_Z, Blocks.HAY_BLOCK);
        put(CORE_X + 1, -PIT + 2, CORE_Z, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.SIGNAL_FIRE, true));
        // The crane that moved the fuel, now hanging over the pit
        for (int dx = -8; dx <= 1; dx++) put(CORE_X + dx, 7, CORE_Z + 1, Blocks.POLISHED_DEEPSLATE);
        for (int y = 4; y <= 6; y++) put(CORE_X + 1, y, CORE_Z + 1, Blocks.CHAIN);
        put(CORE_X + 1, 3, CORE_Z + 1, Blocks.IRON_BLOCK);
    }

    private void pit(int x, int z, double distance) {
        boolean inside = distance < 5.3;
        for (int y = -PIT - 1; y <= 0; y++) {
            if (!inside || y < -PIT) put(x, y, z, y == 0 ? Blocks.YELLOW_CONCRETE : hash(x, y, z) < 0.12f ? Blocks.MAGMA_BLOCK : Blocks.BLACKSTONE);
            else if (y > -PIT) put(x, y, z, AIR);
            else put(x, y, z, melted(x, z, distance));
        }
        // Broken fuel channels stick out of the melted core
        boolean clear = x == CORE_X || z == CORE_Z && x > CORE_X;
        if (inside && !clear && distance < 4 && (x + z) % 2 == 0) {
            int height = (int) (hash(x, 7, z) * 4);
            for (int y = -PIT + 1; y <= -PIT + height; y++) put(x, y, z, y == -PIT + height ? Blocks.IRON_BARS : WastelandMaterials.GRAPHITE_BLOCK.get());
        }
    }

    private Block melted(int x, int z, double distance) {
        float roll = hash(x, 8, z);
        if (distance < 2.5 && roll < 0.3f) return UraniumBlocks.RADIOACTIVE_URANIUM_ORE.get();
        if (distance < 3.5 && roll < 0.45f) return UraniumBlocks.URANIUM_BLOCK.get();
        // Not hot at the ladder and the chest
        if (roll < 0.65f && x != CORE_X) return Blocks.MAGMA_BLOCK;
        return roll < 0.85f ? WastelandMaterials.TRINITITE.get() : Blocks.CRYING_OBSIDIAN;
    }

    // ---------------------------------------------------------------- the other buildings

    private void turbineHall() {
        shell(28, 5, 45, 17, 7, true);
        for (int z : new int[]{8, 14}) turbine(31, 41, z);
        // Steam pipes from the reactor
        for (int z : new int[]{10, 12}) {
            for (int x = 24; x <= 30; x++) if (hash(x, 13, z) > 0.12f) put(x, 4, z, Blocks.WEATHERED_COPPER);
            for (int y = 1; y <= 3; y++) put(26, y, z, Blocks.POLISHED_DEEPSLATE_WALL);
        }
        chest(44, 1, 11, Direction.WEST, loot("power_plant"));
        text(36.5, 5, 5, Direction.NORTH, Component.literal("Turbine Hall").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.BOLD), 3);
    }

    private void turbine(int x0, int x1, int z) {
        for (int x = x0; x <= x1; x++) {
            boolean ring = (x - x0) % 4 == 0;
            for (int dz = -1; dz <= 1; dz++) {
                put(x, 1, z + dz, Blocks.POLISHED_DEEPSLATE);
                put(x, 2, z + dz, ring ? Blocks.IRON_BLOCK : Blocks.CYAN_TERRACOTTA);
                if (dz == 0 || ring) put(x, 3, z + dz, ring ? Blocks.IRON_BLOCK : Blocks.CYAN_TERRACOTTA);
            }
        }
    }

    private void controlRoom() {
        shell(28, 19, 40, 25, 4, false);
        for (int x = 31; x <= 38; x++) {
            put(x, 1, 24, Blocks.POLISHED_DEEPSLATE);
            put(x, 2, 24, x % 3 == 0 ? Blocks.REDSTONE_LAMP.defaultBlockState().setValue(RedstoneLampBlock.LIT, hash(x, 14, 24) < 0.6f)
                    : (x % 3 == 1 ? Blocks.OBSERVER : Blocks.BLACK_CONCRETE).defaultBlockState());
            if (x % 2 == 0) put(x, 1, 22, Blocks.POLISHED_DEEPSLATE_SLAB);
        }
        chest(39, 1, 20, Direction.WEST, loot("power_plant"));
        chest(39, 1, 23, Direction.WEST, loot("power_plant"));
        put(30, 1, 24, WastelandMaterials.TRINITITE_LAMP.get());
        text(33, 3, 19, Direction.NORTH, Component.literal("Control Room").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.BOLD), 2.2f);
    }

    // Walls and a roof with holes in them. There is a door in the west, and a wide one in the east of a hall.
    private void shell(int x0, int z0, int x1, int z1, int height, boolean hall) {
        int middle = (z0 + z1) / 2;
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean edgeX = x == x0 || x == x1, edgeZ = z == z0 || z == z1;
                put(x, 0, z, hash(x, 15, z) < 0.1f ? Blocks.COBBLESTONE : Blocks.POLISHED_ANDESITE);
                for (int y = 1; y <= height && (edgeX || edgeZ); y++) {
                    if (x == x0 && Math.abs(z - middle) <= (hall ? 1 : 0) && y <= (hall ? 3 : 2)) continue;
                    if (y > 1 && isHole(x, y, z, 0.15f)) continue;
                    boolean window = hall ? y >= 4 && y <= 5 && !(z == z0 && x > 31 && x < 42) && (x + z) % 4 < 2 : y == 2 && edgeZ && x % 3 == 1;
                    if (window) {
                        if (hash(x, y, z) < 0.4f) put(x, y, z, Blocks.GLASS_PANE);
                    } else {
                        put(x, y, z, edgeX && edgeZ ? Blocks.POLISHED_ANDESITE.defaultBlockState() : worn(Blocks.LIGHT_GRAY_CONCRETE, x, y, z));
                    }
                }
                if (!isHole(x, height + 1, z, 0.25f)) put(x, height + 1, z, Blocks.SMOOTH_STONE);
            }
        }
    }

    // Waste that nobody came to collect
    private void yard() {
        for (int x = 42; x <= 45; x++) {
            for (int z = 20; z <= 25; z++) {
                put(x, 0, z, hash(x, 16, z) < 0.4f ? RegionBlocks.TOXIC_SLUDGE.get() : Blocks.SMOOTH_STONE);
                int height = (int) (hash(x, 17, z) * 3);
                for (int y = 1; y <= height; y++) put(x, y, z, RegionBlocks.WASTE_BARREL.get());
            }
        }
        car(22, 21, 0, true, pick(CAR_COLORS));
        for (int i = 0; i < 26; i++) {
            int x = 2 + (int) (hash(i, 18, 0) * 26), z = 2 + (int) (hash(i, 19, 0) * 24);
            double distance = Math.hypot(x - CORE_X, z - CORE_Z);
            if (distance > 10.5 && Math.abs(x - CORE_X) > 2) put(x, 1, z, i % 4 == 0 ? WastelandMaterials.GRAPHITE_BLOCK.get() : Blocks.COBBLESTONE);
        }
    }

    private void inhabitants() {
        for (int[] at : new int[][]{{24, 5}, {25, 18}, {36, 11}, {42, 10}, {8, 25}, {33, 21}}) inhabitant(ModEntities.SMART_ZOMBIE.get(), at[0], 1, at[1]);
        inhabitant(CreatureTypes.GLOWING_ONE.get(), CORE_X + 7, 1, CORE_Z);
        inhabitant(CreatureTypes.GLOWING_ONE.get(), CORE_X - 7, 1, CORE_Z);
        inhabitant(CreatureTypes.GLOWING_ONE.get(), 36, 1, 21);
    }
}
