package net.cozy.nukemod.wasteland.ruins;

import net.cozy.nukemod.creatures.CreatureTypes;
import net.cozy.nukemod.creatures.SentryBotEntity;
import net.cozy.nukemod.labs.LabItems;
import net.cozy.nukemod.labs.Nation;
import net.cozy.nukemod.materials.WastelandMaterials;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * A small secret lab. Above the ground there is only a hatch among rocks or wrecks. A ladder leads down to
 * a hall with four rooms, and a locked armory with a prototype weapon. The keycard for it is in the office.
 */
class LabBuilder extends LabInterior {

    static final int SIZE = 36;
    /** From the surface down to the floor. */
    static final int DEPTH = 24;
    static final int HATCH_X = 18, HATCH_Z = 5;

    private static final int HALL_HEIGHT = 6, ROOM_HEIGHT = 4;

    LabBuilder(LandmarkPiece piece, WorldGenLevel level, BoundingBox chunk, Nation nation) {
        super(piece, level, chunk, nation);
        floorY = -DEPTH;
    }

    @Override
    void build() {
        room(15, 5, 21, 9, ROOM_HEIGHT);     // airlock
        room(14, 11, 22, 26, HALL_HEIGHT);   // hall
        room(3, 11, 12, 18, 5);              // research
        room(3, 20, 12, 26, ROOM_HEIGHT);    // quarters
        room(24, 11, 33, 18, ROOM_HEIGHT);   // office
        room(24, 20, 33, 26, HALL_HEIGHT);   // weapons test
        room(14, 28, 22, 33, ROOM_HEIGHT);   // armory
        shaft();
        hatch();

        doorway(17, 10, 19, 10);
        doorway(13, 14, 13, 15);
        doorway(13, 22, 13, 23);
        doorway(23, 14, 23, 15);
        doorway(23, 22, 23, 23);

        hall();
        research();
        quarters();
        office();
        weaponsTest();
        armory();
        mess();
        guards();
    }

    // ---------------------------------------------------------------- way in

    private void shaft() {
        for (int x = HATCH_X - 1; x <= HATCH_X + 1; x++) {
            for (int z = HATCH_Z - 1; z <= HATCH_Z + 1; z++) {
                for (int y = ROOM_HEIGHT + 1 - DEPTH; y <= 0; y++) put(x, y, z, Blocks.DEEPSLATE_BRICKS);
            }
        }
        ladder(HATCH_X, 1 - DEPTH, -1, HATCH_Z, Direction.SOUTH);
        put(HATCH_X, 0, HATCH_Z, Blocks.DARK_OAK_TRAPDOOR.defaultBlockState()
                .setValue(TrapDoorBlock.FACING, Direction.SOUTH).setValue(TrapDoorBlock.HALF, Half.TOP));
    }

    // Rocks that lean over the hatch, or a pile of wrecks. From afar it looks like nothing special.
    private void hatch() {
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                int x = HATCH_X + dx, z = HATCH_Z + dz;
                double away = Math.hypot(dx, dz);
                if (away > 4.4) continue;
                if (away > 1.5) {
                    put(x, 0, z, hash(x, 20, z) < 0.5f ? Blocks.COARSE_DIRT : Blocks.GRAVEL);
                    support(x, -1, z, 6, Blocks.DIRT);
                }
                for (int y = 1; y <= 7; y++) put(x, y, z, AIR);
                boolean path = dz > 0 && Math.abs(dx) <= 1 || away < 1.1;
                int height = path ? 0 : (int) Math.round(3.6 - Math.abs(away - 2.2) * 1.5 + smooth(x, 21, z, 3) * 1.6 - (dz > 1 ? 1.5 : 0));
                for (int y = 1; y <= height; y++) put(x, y, z, camouflage(x, y, z));
            }
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -2; dz <= 0; dz++) put(HATCH_X + dx, 4, HATCH_Z + dz, camouflage(HATCH_X + dx, 4, HATCH_Z + dz)); // a roof
        }
    }

    private Block camouflage(int x, int y, int z) {
        float roll = hash(x, y + 40, z);
        if (aurelia) return roll < 0.3f ? Blocks.MOSSY_COBBLESTONE : roll < 0.55f ? Blocks.COBBLESTONE : roll < 0.75f ? Blocks.ANDESITE : Blocks.STONE;
        return roll < 0.45f ? WastelandMaterials.SCRAP_HEAP.get() : roll < 0.65f ? Blocks.COARSE_DIRT : roll < 0.8f ? Blocks.COAL_BLOCK : Blocks.BROWN_TERRACOTTA;
    }

    // ---------------------------------------------------------------- rooms

    private void hall() {
        for (int x : new int[]{15, 21}) {
            for (int z : new int[]{13, 18, 25}) {
                for (int y = 1; y <= HALL_HEIGHT; y++) in(x, y, z, y == 4 ? lamp : y == 3 || y == 5 ? stripe : trim);
            }
        }
        for (int z = 11; z <= 26; z++) in(18, 0, z, stripe);
        emblem(16, 3, 27, aurelia ? SUN : HAMMER);
        int site = 1 + Math.floorMod(piece.seed, 98);
        text(18, 5 - DEPTH, 10, Direction.SOUTH, Component.translatable("nation.nukemod." + nation.id() + ".full")
                .withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD), 1.8f);
        text(18, 4 - DEPTH, 10, Direction.SOUTH, Component.translatable("sign.nukemod.lab_site", String.format("%02d", site)).withStyle(ChatFormatting.YELLOW), 1.4f);
        label(13, 14, Direction.EAST, "research");
        label(13, 22, Direction.EAST, "quarters");
        label(23, 14, Direction.WEST, "office");
        label(23, 22, Direction.WEST, "weapons");
    }

    // Tanks with test subjects. One of them broke.
    private void research() {
        tank(5, 13, 2, false);
        tank(4, 17, 1, true);
        tank(9, 12, 1, true);
        if (aurelia) inhabitant(CreatureTypes.CAVE_GHOUL.get(), 5, 1 - DEPTH, 13);
        else inhabitant(CreatureTypes.SUPER_MUTANT.get(), 5, 1 - DEPTH, 13);

        lectern(11, 18, Direction.NORTH, 1);
        in(10, 1, 18, Blocks.SMOOTH_QUARTZ);
        in(9, 1, 18, Blocks.BREWING_STAND);
        in(8, 1, 18, Blocks.CAULDRON);
        chest(12, 1 - DEPTH, 11, Direction.WEST, loot("lab_supplies"));
        text(8, 4 - DEPTH, 19, Direction.NORTH, Component.translatable("sign.nukemod.project_" + nation.id()).withStyle(ChatFormatting.RED, ChatFormatting.BOLD), 1.3f);
    }

    private void quarters() {
        Block bed = aurelia ? Blocks.BLUE_BED : Blocks.RED_BED;
        for (int x = 3; x <= 11; x += 2) bed(x, 1 - DEPTH, 25, Direction.SOUTH, bed);
        for (int x = 4; x <= 10; x += 2) in(x, 1, 26, Blocks.BARREL);
        in(5, 1, 22, Blocks.DARK_OAK_FENCE);
        in(5, 2, 22, Blocks.DARK_OAK_PRESSURE_PLATE);
        stairs(4, 1 - DEPTH, 22, Blocks.DARK_OAK_STAIRS, Direction.WEST);
        stairs(6, 1 - DEPTH, 22, Blocks.DARK_OAK_STAIRS, Direction.EAST);
        in(3, 1, 20, Blocks.SMOKER);
        in(4, 1, 20, Blocks.CRAFTING_TABLE);
        in(6, 1, 25, Blocks.SKELETON_SKULL);
        chest(8, 1 - DEPTH, 20, Direction.SOUTH, loot("lab_supplies"));
    }

    // The director's desk. The keycard is in the chest behind it.
    private void office() {
        for (int x = 26; x <= 31; x++) for (int z = 13; z <= 17; z++) in(x, 1, z, aurelia ? Blocks.BLUE_CARPET : Blocks.RED_CARPET);
        for (int x = 24; x <= 33; x++) if (x % 4 != 1) for (int y = 1; y <= 3; y++) in(x, y, 11, Blocks.BOOKSHELF);
        for (int z = 14; z <= 16; z++) in(31, 1, z, Blocks.DARK_OAK_PLANKS);
        in(31, 2, 14, Blocks.LANTERN);
        stairs(32, 1 - DEPTH, 15, Blocks.DARK_OAK_STAIRS, Direction.EAST);
        chest(33, 1 - DEPTH, 17, Direction.WEST, loot(nation.adjective + "_office"));
        lectern(27, 18, Direction.NORTH, 0);
        text(29, 3 - DEPTH, 19, Direction.NORTH, Component.translatable("sign.nukemod.lab_motto_" + nation.id()).withStyle(ChatFormatting.GOLD), 0.9f);
    }

    private void weaponsTest() {
        for (int x = 26; x <= 31; x++) {
            for (int z = 21; z <= 25; z++) in(x, 0, z, (x + z) % 2 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE);
        }
        if (aurelia) { // a coil
            for (int x = 28; x <= 30; x++) for (int z = 22; z <= 24; z++) in(x, 1, z, Blocks.WAXED_COPPER_BLOCK);
            for (int y = 2; y <= 4; y++) in(29, y, 23, Blocks.WAXED_CUT_COPPER);
            for (Direction side : Direction.Plane.HORIZONTAL) in(29 + side.getStepX(), 5, 23 + side.getStepZ(), Blocks.WAXED_COPPER_BLOCK);
            in(29, 5, 23, Blocks.SEA_LANTERN);
            in(29, 6, 23, Blocks.LIGHTNING_ROD);
        } else { // a missile that never left
            for (int y = 2; y <= 4; y++) in(29, y, 23, Blocks.WHITE_CONCRETE);
            in(29, 1, 23, Blocks.COAL_BLOCK);
            in(29, 5, 23, Blocks.RED_CONCRETE);
            in(29, 6, 23, Blocks.POLISHED_BLACKSTONE_WALL);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                stairs(29 + side.getStepX(), 1 - DEPTH, 23 + side.getStepZ(), Blocks.POLISHED_BLACKSTONE_STAIRS, side.getOpposite());
            }
        }
        for (int z = 21; z <= 25; z += 2) in(33, 2, z, Blocks.TARGET);
        chest(24, 1 - DEPTH, 26, Direction.NORTH, loot("lab_supplies"));
        in(25, 1, 26, Blocks.SMITHING_TABLE);
    }

    private void armory() {
        door(18, 1 - DEPTH, 27, Blocks.IRON_DOOR, Direction.SOUTH);
        in(19, 2, 27, LabItems.readerOf(nation).defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
        for (int x = 17; x <= 19; x++) for (int z = 31; z <= 33; z++) in(x, 0, z, stripe);
        for (int x : new int[]{16, 20}) for (int y = 1; y <= ROOM_HEIGHT; y++) in(x, y, 32, y == 3 ? lamp : trim);
        in(18, 1, 32, Blocks.CHISELED_QUARTZ_BLOCK);
        chest(18, 2 - DEPTH, 32, Direction.NORTH, loot(nation.adjective + "_armory"));
        for (int z = 29; z <= 32; z++) {
            for (int x : new int[]{14, 22}) for (int y = 1; y <= 2; y++) in(x, y, z, z % 2 == 0 ? Blocks.BARREL : Blocks.IRON_BARS);
        }
        text(18, 4 - DEPTH, 34, Direction.NORTH, Component.translatable("sign.nukemod.lab_prototype").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD), 1.3f);
    }

    // ---------------------------------------------------------------- details

    private void mess() {
        for (int x = 14; x <= 22; x++) {
            for (int z = 11; z <= 26; z++) {
                BlockPos pos = world(x, 1 - DEPTH, z);
                if (x == 18 || hash(x, 63, z) > 0.07f || !chunk.isInside(pos) || !level.getBlockState(pos).isAir()) continue;
                float kind = hash(x, 64, z);
                in(x, 1, z, kind < 0.4f ? Blocks.COBWEB : kind < 0.7f ? Blocks.COBBLED_DEEPSLATE_SLAB : kind < 0.85f ? Blocks.SKELETON_SKULL : WastelandMaterials.SCRAP_HEAP.get());
            }
        }
    }

    private void guards() {
        for (int[] at : new int[][]{{17, 20}, {19, 24}, {27, 21}, {16, 30}}) {
            in(at[0], 1, at[1], AIR);
            inhabitant(CreatureTypes.SENTRY_BOT.get(), at[0], 1 - DEPTH, at[1], (SentryBotEntity bot) -> bot.setNation(nation));
        }
        for (int[] at : new int[][]{{27, 25}, {10, 15}}) {
            if (aurelia) inhabitant(CreatureTypes.CAVE_GHOUL.get(), at[0], 1 - DEPTH, at[1]);
            else inhabitant(CreatureTypes.SUPER_MUTANT.get(), at[0], 1 - DEPTH, at[1]);
        }
        if (aurelia) inhabitant(CreatureTypes.GLOWING_ONE.get(), 11, 1 - DEPTH, 16);
    }
}
