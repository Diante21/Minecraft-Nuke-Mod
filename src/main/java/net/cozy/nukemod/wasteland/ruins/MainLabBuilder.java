package net.cozy.nukemod.wasteland.ruins;

import net.cozy.nukemod.creatures.CreatureTypes;
import net.cozy.nukemod.creatures.SentryBotEntity;
import net.cozy.nukemod.labs.LabItems;
import net.cozy.nukemod.labs.Nation;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * The main lab of a country, there are only a few in the world. A gatehouse above the ground opens with a keycard
 * from a small lab. Below it are two floors around a hall that holds the country's greatest weapon, and
 * at the very bottom something guards the launch key.
 */
class MainLabBuilder extends LabInterior {

    static final int SIZE = 72;
    static final int DOOR_X = 36, DOOR_Z = 4;
    static final int HOUSE_HALF = 8; // half the width of the gatehouse
    private static final int UPPER = -20, LOWER = -36;
    static final int DEPTH = -LOWER;

    MainLabBuilder(LandmarkPiece piece, WorldGenLevel level, BoundingBox chunk, Nation nation) {
        super(piece, level, chunk, nation);
    }

    @Override
    void build() {
        floorY = LOWER;
        room(26, 31, 46, 51, 14);  // around the great weapon
        room(6, 31, 23, 51, 7);    // cells
        room(49, 31, 66, 51, 6);   // depot
        room(24, 54, 48, 68, 10);  // vault
        doorway(24, 40, 25, 42);
        doorway(47, 40, 48, 42);
        doorway(35, 52, 37, 53);
        cells();
        depot();
        vault();

        floorY = UPPER;
        room(26, 31, 46, 51, 9);
        room(6, 31, 23, 39, 5);    // barracks
        room(6, 42, 23, 51, 5);    // research
        room(49, 31, 66, 39, 5);   // director
        room(49, 42, 66, 51, 5);   // laboratory
        room(24, 54, 48, 67, 7);   // command
        doorway(24, 34, 25, 35);
        doorway(24, 46, 25, 47);
        doorway(47, 34, 48, 35);
        doorway(47, 46, 48, 47);
        doorway(35, 52, 37, 53);
        hall();
        barracks();
        research();
        director();
        laboratory();
        command();

        floorY = 0;
        gatehouse();
        stairway();
        guards();
    }

    private void steps(int x0, int x1, int y, int z, Direction up) {
        for (int x = x0; x <= x1; x++) {
            stairs(x, y, z, aurelia ? Blocks.SMOOTH_QUARTZ_STAIRS : Blocks.POLISHED_BLACKSTONE_STAIRS, up);
            put(x, y - 1, z, trim);
        }
    }

    // ---------------------------------------------------------------- way in

    private void gatehouse() {
        for (int x = 25; x <= 47; x++) {
            for (int z = 0; z <= 21; z++) {
                for (int y = 1; y <= 12; y++) put(x, y, z, AIR);
                put(x, 0, z, hash(x, 20, z) < 0.6f ? Blocks.GRAVEL : Blocks.COARSE_DIRT);
                support(x, -1, z, 12, Blocks.DIRT);
            }
        }
        for (int x = 28; x <= 44; x++) {
            for (int z = 4; z <= 18; z++) {
                boolean edge = x == 28 || x == 44 || z == 4 || z == 18;
                boolean pillar = edge && (x % 4 == 0) && (z % 7 == 4 || z == 4 || z == 18);
                put(x, 0, z, floor);
                for (int y = 1; y <= 6; y++) put(x, y, z, !edge ? AIR : (pillar ? trim : y == 5 ? stripe : wall(x, y + 100, z)).defaultBlockState());
                put(x, 7, z, trim);
                if (edge && (x + z) % 2 == 0) put(x, 8, z, trim);
            }
        }
        for (int[] at : new int[][]{{32, 8}, {40, 8}, {32, 14}, {40, 14}}) put(at[0], 7, at[1], lamp);
        door(DOOR_X, 1, DOOR_Z, Blocks.IRON_DOOR, Direction.SOUTH);
        put(DOOR_X + 1, 2, DOOR_Z, LabItems.readerOf(nation).defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
        for (int x : new int[]{33, 39}) put(x, 3, 4, lamp);
        for (int x = 31; x <= 41; x += 5) for (int y = 8; y <= (x == 36 ? 12 : 10); y++) put(x, y, 16, Blocks.IRON_BARS);
        text(36, 5, 4, Direction.NORTH, Component.translatable("nation.nukemod." + nation.id() + ".full").withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD), 3);
        text(36, 4, 4, Direction.NORTH, Component.translatable("sign.nukemod.main_lab").withStyle(ChatFormatting.YELLOW), 1.6f);
        for (int x : new int[]{30, 42}) {
            put(x, 1, 8, Blocks.SMOOTH_STONE);
            put(x, 1, 9, Blocks.SMOOTH_STONE);
            put(x, 2, 9, Blocks.LANTERN);
        }
    }

    // Straight down from the gatehouse to the upper floor
    private void stairway() {
        for (int step = 0; step <= 21; step++) {
            int z = 9 + step, y = Math.max(-step, UPPER);
            for (int x = 34; x <= 38; x++) {
                boolean side = x == 34 || x == 38;
                if (z == 30 && side) continue; // the wall of the hall
                for (int dy = -1; dy <= 5; dy++) {
                    int at = y + dy;
                    if (at > 0 || at == 0 && (side || dy == 5)) continue; // the gatehouse
                    boolean solid = side || dy <= 0 || dy == 5;
                    put(x, at, z, !solid ? AIR : (side && dy == 3 ? step % 4 == 2 ? lamp : stripe : side ? wall(x, at, z) : trim).defaultBlockState());
                }
            }
            if (y > UPPER) steps(35, 37, y, z, Direction.NORTH);
        }
        text(36, UPPER + 5, 30, Direction.SOUTH, Component.translatable("sign.nukemod.main_lab").withStyle(ChatFormatting.YELLOW), 1.5f);
    }

    // ---------------------------------------------------------------- the hall and its two floors

    private void hall() {
        fill(31, UPPER - 1, 36, 41, UPPER, 46, AIR);
        for (int x = 30; x <= 42; x++) {
            for (int z = 35; z <= 47; z++) {
                boolean edge = x == 30 || x == 42 || z == 35 || z == 47;
                if (!edge) continue;
                in(x, 0, z, stripe);
                if (z != 35 || x < 31 || x > 32) in(x, 1, z, Blocks.IRON_BARS);
            }
        }
        for (int x : new int[]{27, 45}) for (int z : new int[]{32, 50}) for (int y = 1; y <= 9; y++) in(x, y, z, y % 4 == 0 ? lamp : y % 4 == 3 ? stripe : trim);

        // Two flights with a landing half way down
        for (int step = 0; step < 8; step++) steps(31, 32, UPPER - step, 36 + step, Direction.NORTH);
        for (int x = 31; x <= 41; x++) {
            for (int z = 44; z <= 46; z++) put(x, UPPER - 8, z, trim);
            if (x >= 33 && x <= 39) put(x, UPPER - 7, 44, Blocks.IRON_BARS);
        }
        for (int x : new int[]{31, 41}) for (int y = LOWER + 1; y < UPPER - 8; y++) put(x, y, 46, trim);
        for (int step = 0; step < 8; step++) steps(40, 41, UPPER - 8 - step, 43 - step, Direction.SOUTH);
        greatWeapon();

        emblem(34, 5, 52, aurelia ? SUN : HAMMER);
        label(25, 34, Direction.EAST, "quarters");
        label(25, 46, Direction.EAST, "research");
        label(47, 34, Direction.WEST, "office");
        label(47, 46, Direction.WEST, "weapons");
    }

    // Stands on the lower floor and reaches up through the hole
    private void greatWeapon() {
        int x = 36, z = 40, bottom = LOWER + 1, top = UPPER + 6;
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) put(x + dx, bottom, z + dz, (dx + dz) % 2 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE);
        for (int y = bottom + 1; y <= top; y++) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    int far = Math.max(Math.abs(dx), Math.abs(dz)), sum = Math.abs(dx) + Math.abs(dz), left = top - y;
                    Block block = null;
                    if (aurelia) { // a coil with rings around it
                        if (far == 0) block = left < 2 ? lamp : Blocks.WAXED_CUT_COPPER;
                        else if (y % 5 == 0 && far == 2 && sum < 4) block = Blocks.WAXED_COPPER_BLOCK;
                        else if (y % 5 == 0 && sum == 1) block = Blocks.LIGHT_BLUE_STAINED_GLASS;
                    } else if (left == 0 ? far == 0 : left < 3 ? sum <= 1 : far <= 1) { // a missile
                        block = left < 5 ? Blocks.RED_CONCRETE : left == 9 || left == 10 ? Blocks.BLACK_CONCRETE : Blocks.WHITE_CONCRETE;
                    } else if (y < bottom + 5 && sum == 2 && far == 2) {
                        block = Blocks.RED_CONCRETE; // its fins
                    }
                    if (block != null) put(x + dx, y, z + dz, block);
                }
            }
        }
    }

    // ---------------------------------------------------------------- upper floor

    private void barracks() {
        for (int x = 7; x <= 21; x += 2) {
            bed(x, floorY + 1, 38, Direction.SOUTH, aurelia ? Blocks.BLUE_BED : Blocks.RED_BED);
            if (x < 21) in(x + 1, 1, 39, Blocks.BARREL);
        }
        for (int x : new int[]{9, 14, 19}) {
            in(x, 1, 33, Blocks.DARK_OAK_FENCE);
            in(x, 2, 33, Blocks.DARK_OAK_PRESSURE_PLATE);
            stairs(x - 1, floorY + 1, 33, Blocks.DARK_OAK_STAIRS, Direction.WEST);
        }
        chest(6, floorY + 1, 32, Direction.EAST, loot("lab_supplies"));
        openBook(22, floorY + 1, 32, Direction.WEST, nation.id() + "_1");
    }

    private void research() {
        tank(9, 45, 2, false);
        tank(15, 45, 2, true);
        for (int x = 7; x <= 16; x++) in(x, 1, 51, x % 3 == 0 ? Blocks.BREWING_STAND : x % 3 == 1 ? Blocks.SMOOTH_QUARTZ : Blocks.CAULDRON);
        openBook(20, floorY + 1, 51, Direction.NORTH, nation.id() + "_2");
        chest(22, floorY + 1, 43, Direction.WEST, loot("lab_supplies"));
        inhabitant(subject(), 9, floorY + 1, 45);
        text(12, floorY + 4, 52, Direction.NORTH, Component.translatable("sign.nukemod.project_" + nation.id()).withStyle(ChatFormatting.RED, ChatFormatting.BOLD), 1.6f);
    }

    private EntityType<? extends Mob> subject() {
        return aurelia ? CreatureTypes.CAVE_GHOUL.get() : CreatureTypes.SUPER_MUTANT.get();
    }

    private void director() {
        for (int x = 54; x <= 63; x++) for (int z = 33; z <= 37; z++) in(x, 1, z, aurelia ? Blocks.BLUE_CARPET : Blocks.RED_CARPET);
        for (int x = 50; x <= 65; x++) if (x % 5 != 3) for (int y = 1; y <= 3; y++) in(x, y, 31, Blocks.BOOKSHELF);
        for (int z = 34; z <= 36; z++) in(63, 1, z, Blocks.DARK_OAK_PLANKS);
        in(63, 2, 34, Blocks.LANTERN);
        stairs(64, floorY + 1, 35, Blocks.DARK_OAK_STAIRS, Direction.EAST);
        chest(66, floorY + 1, 37, Direction.WEST, loot(nation.adjective + "_office"));
        openBook(57, floorY + 1, 39, Direction.NORTH, nation.id() + "_4");
        text(60, floorY + 4, 40, Direction.NORTH, Component.translatable("sign.nukemod.lab_motto_" + nation.id()).withStyle(ChatFormatting.GOLD), 1.2f);
    }

    private void laboratory() {
        for (int x = 53; x <= 62; x++) for (int z = 44; z <= 49; z++) in(x, 0, z, (x + z) % 2 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE);
        for (int z = 43; z <= 50; z += 2) in(66, 2, z, Blocks.TARGET);
        for (int x = 54; x <= 60; x += 3) {
            in(x, 1, 51, Blocks.SMITHING_TABLE);
            in(x + 1, 1, 51, Blocks.ANVIL);
        }
        wreckedSuit(57, floorY + 1, 47, Direction.WEST);
        openBook(50, floorY + 1, 51, Direction.NORTH, nation.id() + "_3");
        chest(64, floorY + 1, 51, Direction.NORTH, loot("lab_supplies"));
    }

    // The record that says who really fired first is here
    private void command() {
        for (int x = 26; x <= 46; x++) {
            for (int y = 2; y <= 5; y++) {
                boolean frame = x % 7 == 5 || y == 2 || y == 5;
                in(x, y, 68, frame ? Blocks.BLACK_CONCRETE : hash(x, y, 7) < 0.2f ? Blocks.REDSTONE_LAMP : aurelia ? Blocks.CYAN_TERRACOTTA : Blocks.GREEN_TERRACOTTA);
            }
        }
        for (int z = 58; z <= 64; z += 3) {
            for (int x = 27; x <= 45; x++) {
                if (x >= 34 && x <= 38) continue;
                in(x, 1, z, x % 3 == 0 ? Blocks.CHISELED_STONE_BRICKS : Blocks.SMOOTH_STONE);
                if (x % 3 == 1) in(x, 2, z, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR));
                if (x % 3 == 0) stairs(x, floorY + 1, z - 1, Blocks.POLISHED_ANDESITE_STAIRS, Direction.NORTH);
            }
        }
        openBook(36, floorY + 1, 65, Direction.NORTH, nation.id() + "_5");
        text(36, floorY + 6, 68, Direction.NORTH, Component.literal("06:12").withStyle(ChatFormatting.RED, ChatFormatting.BOLD), 4);
        chest(47, floorY + 1, 56, Direction.WEST, loot("lab_supplies"));
    }

    // ---------------------------------------------------------------- lower floor

    private void cells() {
        for (int z : new int[]{34, 41, 48}) {
            tank(9, z, 2, z == 41);
            if (z != 41) inhabitant(subject(), 9, floorY + 1, z);
        }
        tank(18, 34, 2, true);
        for (int z = 46; z <= 51; z++) for (int y = 1; y <= 3; y++) in(16, y, z, z == 48 || z == 49 ? AIR : Blocks.IRON_BARS.defaultBlockState());
        chest(18, floorY + 1, 51, Direction.NORTH, loot("lab_supplies"));
        inhabitant(subject(), 14, floorY + 1, 41);
        inhabitant(subject(), 20, floorY + 1, 45);
        inhabitant(aurelia ? CreatureTypes.GLOWING_ONE.get() : CreatureTypes.MUTANT_HOUND.get(), 19, floorY + 1, 41);
    }

    private void depot() {
        for (int x = 52; x <= 64; x += 4) {
            for (int z = 32; z <= 50; z++) {
                if (z >= 39 && z <= 43) continue;
                float kind = hash(x, 40, z);
                in(x, 1, z, kind < 0.4f ? Blocks.BARREL : kind < 0.8f ? stripe : trim);
                if (hash(x, 41, z) < 0.6f) in(x, 2, z, hash(x, 42, z) < 0.5f ? Blocks.BARREL : Blocks.CHISELED_STONE_BRICKS);
            }
        }
        chest(66, floorY + 1, 34, Direction.WEST, loot(nation.adjective + "_armory"));
        chest(66, floorY + 1, 41, Direction.WEST, loot("lab_supplies"));
        chest(66, floorY + 1, 48, Direction.WEST, loot("lab_supplies"));
    }

    private void vault() {
        for (int x = 34; x <= 38; x++) for (int z = 64; z <= 68; z++) in(x, 0, z, stripe);
        for (int x : new int[]{27, 45}) for (int z : new int[]{57, 65}) for (int y = 1; y <= 10; y++) in(x, y, z, y % 4 == 0 ? lamp : y % 4 == 3 ? stripe : trim);
        in(36, 1, 67, Blocks.CHISELED_QUARTZ_BLOCK);
        chest(36, floorY + 2, 67, Direction.NORTH, loot(nation.adjective + "_main_lab"));
        emblem(34, 5, 69, aurelia ? SUN : HAMMER);
        text(36, floorY + 4, 69, Direction.NORTH, Component.translatable("sign.nukemod.launch_authority").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD), 1.6f);
        text(36, floorY + 4, 52, Direction.NORTH, Component.translatable("sign.nukemod.guardian_" + nation.id()).withStyle(ChatFormatting.RED, ChatFormatting.BOLD), 1.6f);

        // The first of its kind
        if (aurelia) {
            inhabitant(CreatureTypes.GLOWING_ONE.get(), 36, floorY + 1, 62, ghoul -> strengthen(ghoul, "patient_zero", 160, 11));
            for (int x : new int[]{32, 40}) inhabitant(CreatureTypes.GLOWING_ONE.get(), x, floorY + 1, 61);
        } else {
            inhabitant(CreatureTypes.MUTANT_BEHEMOTH.get(), 36, floorY + 1, 61, mutant -> strengthen(mutant, "subject_eleven", 240, 18));
        }
    }

    private static void strengthen(Mob mob, String name, double health, double damage) {
        mob.setCustomName(Component.translatable("entity.nukemod." + name).withStyle(ChatFormatting.GOLD));
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        mob.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(damage);
        mob.setHealth(mob.getMaxHealth());
    }

    private void guards() {
        for (int[] at : new int[][]{{40, UPPER, 33}, {28, UPPER, 42}, {44, UPPER, 42}, {36, UPPER, 49}, {60, UPPER, 42}, {36, UPPER, 57},
                {29, LOWER, 34}, {43, LOWER, 48}, {58, LOWER, 41}}) {
            inhabitant(CreatureTypes.SENTRY_BOT.get(), at[0], at[1] + 1, at[2], (SentryBotEntity bot) -> bot.setNation(nation));
        }
    }
}
