package net.cozy.nukemod.wasteland.ruins;

import net.cozy.nukemod.labs.Nation;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Rooms and fittings that all labs of the two countries share. Heights in them are counted from the floor. */
abstract class LabInterior extends LandmarkBuilder {

    private static final int RECORDS = 4; // of each country, in loot_tables/lore

    // From the top down. The letters are explained in emblem().
    static final String[] SUN = {"YBYBY", "BYYYB", "BYYYB", "YBYBY"};
    static final String[] HAMMER = {"KKKKR", "KKKKR", "RRKRR", "RRKRR"};

    final Nation nation;
    final boolean aurelia;
    final Block base, trim, stripe, floor, lamp;

    /** How high the floor of the rooms is that are being built. */
    int floorY;

    LabInterior(LandmarkPiece piece, WorldGenLevel level, BoundingBox chunk, Nation nation) {
        super(piece, level, chunk);
        this.nation = nation;
        aurelia = nation == Nation.AURELIA;
        base = aurelia ? Blocks.WHITE_CONCRETE : Blocks.POLISHED_BLACKSTONE_BRICKS;
        trim = aurelia ? Blocks.SMOOTH_QUARTZ : Blocks.POLISHED_BLACKSTONE;
        stripe = aurelia ? Blocks.BLUE_CONCRETE : Blocks.RED_CONCRETE;
        floor = aurelia ? Blocks.POLISHED_DIORITE : Blocks.POLISHED_DEEPSLATE;
        lamp = aurelia ? Blocks.SEA_LANTERN : Blocks.SHROOMLIGHT;
    }

    // Heights inside the lab are counted from its floor
    final void in(int x, int y, int z, BlockState state) {
        put(x, y + floorY, z, state);
    }

    final void in(int x, int y, int z, Block block) {
        put(x, y + floorY, z, block);
    }

    final void room(int x0, int z0, int x1, int z1, int height) {
        for (int x = x0 - 1; x <= x1 + 1; x++) {
            for (int z = z0 - 1; z <= z1 + 1; z++) {
                boolean wall = x < x0 || x > x1 || z < z0 || z > z1;
                in(x, 0, z, isRuined(x, 0, z) ? Blocks.COBBLED_DEEPSLATE : floor);
                for (int y = 1; y <= height; y++) {
                    if (wall) in(x, y, z, wall(x, y, z));
                    else in(x, y, z, AIR);
                }
                boolean light = !wall && (x - x0) % 4 == 2 && (z - z0) % 4 == 2;
                in(x, height + 1, z, !light ? trim : hash(x, 60, z) < 0.55f ? lamp : Blocks.REDSTONE_LAMP);
            }
        }
    }

    final Block wall(int x, int y, int z) {
        if (isRuined(x, y, z)) return hash(x, y, z) < 0.5f ? Blocks.CRACKED_STONE_BRICKS : Blocks.COBBLED_DEEPSLATE;
        return y == 1 ? trim : y == 3 ? stripe : base;
    }

    final boolean isRuined(int x, int y, int z) {
        return isHole(x, y, z, 0.17f);
    }

    final void doorway(int x0, int z0, int x1, int z1) {
        fill(x0, floorY + 1, z0, x1, floorY + 3, z1, AIR);
    }

    // Above a doorway that is two wide
    final void label(int x, int z, Direction side, String name) {
        text(x, floorY + 4, z, side, Component.translatable("sign.nukemod.lab_" + name).withStyle(ChatFormatting.YELLOW), 1);
    }

    final void emblem(int x0, int y0, int z, String[] rows) {
        for (int row = 0; row < rows.length; row++) {
            for (int i = 0; i < rows[row].length(); i++) {
                in(x0 + i, y0 + rows.length - 1 - row, z, switch (rows[row].charAt(i)) {
                    case 'Y' -> Blocks.YELLOW_CONCRETE;
                    case 'B' -> Blocks.BLUE_CONCRETE;
                    case 'K' -> Blocks.BLACK_CONCRETE;
                    default -> Blocks.RED_CONCRETE;
                });
            }
        }
    }

    // Glass on all sides, with room for something tall
    final void tank(int x, int z, int radius, boolean broken) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                boolean corner = Math.abs(dx) == radius && Math.abs(dz) == radius, inside = Math.abs(dx) < radius && Math.abs(dz) < radius;
                in(x + dx, 0, z + dz, dx == 0 && dz == 0 ? lamp : trim);
                for (int y = 1; y <= 4; y++) {
                    if (inside) continue;
                    if (corner) in(x + dx, y, z + dz, trim);
                    else if (!broken || hash(x + dx, y + 50, z + dz) < 0.35f) in(x + dx, y, z + dz, aurelia ? Blocks.LIGHT_BLUE_STAINED_GLASS : Blocks.LIME_STAINED_GLASS);
                }
                in(x + dx, 5, z + dz, trim);
            }
        }
    }

    /** An open war record. The number picks a different one within the same lab. */
    final void lectern(int x, int z, Direction facing, int number) {
        int record = 1 + Math.floorMod(piece.seed + number, RECORDS);
        openBook(x, floorY + 1, z, facing, nation.id() + "_" + record);
    }
}
