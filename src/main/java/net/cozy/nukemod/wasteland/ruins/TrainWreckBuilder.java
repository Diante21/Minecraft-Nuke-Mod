package net.cozy.nukemod.wasteland.ruins;

import net.cozy.nukemod.creatures.CreatureTypes;
import net.cozy.nukemod.entities.ModEntities;
import net.cozy.nukemod.materials.WastelandMaterials;
import net.cozy.nukemod.wasteland.regions.Region;
import net.cozy.nukemod.wasteland.regions.RegionBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** A freight train that jumped the track. The cars lie where they stopped, most with their cargo still inside. */
class TrainWreckBuilder extends LandmarkBuilder {

    TrainWreckBuilder(LandmarkPiece piece, WorldGenLevel level, BoundingBox chunk) {
        super(piece, level, chunk);
    }

    private static final int TRACK = 23; // middle of it

    @Override
    void build() {
        prepareGround(piece.getBoundingBox());
        ground();
        track();
        engine();
        boxcar(28, 17, 10, 0.4, Blocks.RED_TERRACOTTA);
        boxcar(13, 15, 10, -0.3, Blocks.BROWN_TERRACOTTA);
        tankCar();
        passengerCar();
        for (int i = 0; i < 22; i++) {
            int x = 10 + (int) (hash(i, 20, 0) * 26), z = 12 + (int) (hash(i, 21, 0) * 20);
            BlockPos pos = world(x, 1, z);
            if (!chunk.isInside(pos) || !level.getBlockState(pos).isAir()) continue;
            put(x, 1, z, i % 3 == 0 ? Blocks.BARREL : i % 3 == 1 ? WastelandMaterials.SCRAP_HEAP.get() : Blocks.COAL_BLOCK);
        }
        for (int[] at : new int[][]{{20, 20}, {33, 13}, {9, 28}}) inhabitant(CreatureTypes.MUTANT_HOUND.get(), at[0], 1, at[1]);
        for (int[] at : new int[][]{{23, 38}, {23, 42}, {28, 30}, {18, 12}}) inhabitant(ModEntities.SMART_ZOMBIE.get(), at[0], 1, at[1]);
    }

    // Burned and torn up around the wreck, and wild land further out
    private void ground() {
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                double away = Math.abs(x - TRACK) * 0.8 + Math.max(0, Math.abs(z - 22) - 14) * 0.5 + smooth(x, 1, z, 4) * 5;
                float roll = hash(x, 2, z);
                if (away >= 15) wild(x, z);
                else put(x, 0, z, roll < 0.35f ? Blocks.GRAVEL : roll < 0.8f ? Blocks.PACKED_MUD : Blocks.BLACKSTONE);
            }
        }
    }

    // The same ground as the land around it
    private void wild(int x, int z) {
        BlockPos pos = world(x, 0, z);
        if (!chunk.isInside(pos)) return;
        Holder<Biome> biome = level.getBiome(pos);
        Region region = Region.of(biome);
        if (region == Region.GLASSED_DESERT) put(x, 0, z, RegionBlocks.GLASSED_SAND.get());
        else if (region == Region.BURNED_FOREST) put(x, 0, z, RegionBlocks.CHARRED_SOIL.get());
        else if (biome.is(Biomes.DESERT)) put(x, 0, z, Blocks.SAND);
    }

    // Torn away where the train came off it
    private void track() {
        for (int z = 0; z < size; z++) {
            for (int dx = -3; dx <= 3; dx++) put(TRACK + dx, 0, z, hash(TRACK + dx, 3, z) < 0.8f ? Blocks.GRAVEL : Blocks.COBBLESTONE);
            if (z > 10 && z < 34 && hash(0, 4, z) < 0.75f) continue;
            for (int dx = -2; dx <= 2; dx++) {
                boolean rail = Math.abs(dx) == 1;
                if (rail) put(TRACK + dx, 1, z, Blocks.POLISHED_DEEPSLATE_SLAB);
                else if (z % 2 == 0) put(TRACK + dx, 1, z, Blocks.DARK_OAK_SLAB);
            }
        }
    }

    // A long hood in front, a cab behind it, and a fire that still smolders
    private void engine() {
        for (int z = 2; z <= 14; z++) {
            int middle = TRACK - Math.round((z - 2) * -0.25f);
            boolean cab = z >= 10;
            for (int dx = -2; dx <= 2; dx++) {
                int x = middle + dx;
                boolean side = Math.abs(dx) == 2;
                put(x, 1, z, side && z % 4 < 2 ? Blocks.COAL_BLOCK : Blocks.POLISHED_BLACKSTONE);
                if (!cab) {
                    if (side) put(x, 2, z, Blocks.IRON_BARS);
                    else for (int y = 2; y <= 4; y++) put(x, y, z, y == 3 ? Blocks.YELLOW_CONCRETE : hash(x, y, z) < 0.1f ? WastelandMaterials.SCRAP_HEAP.get() : Blocks.BLUE_TERRACOTTA);
                    continue;
                }
                put(x, 2, z, Blocks.SMOOTH_STONE);
                for (int y = 3; y <= 5; y++) {
                    boolean wall = side || z == 10 || z == 14;
                    boolean door = z == 12 && dx == -2 && y <= 4;
                    boolean window = y == 4 && !(side && z == 10);
                    put(x, y, z, !wall || door ? AIR : (window ? Blocks.GRAY_STAINED_GLASS : y == 3 ? Blocks.YELLOW_CONCRETE : Blocks.BLUE_TERRACOTTA).defaultBlockState());
                }
                put(x, 6, z, Blocks.BLUE_TERRACOTTA);
            }
            if (z == 12) {
                put(middle - 3, 1, z, Blocks.COBBLESTONE);
                put(middle - 3, 2, z, Blocks.COBBLESTONE_SLAB);
                put(middle - 4, 1, z, Blocks.COBBLESTONE_SLAB);
                chest(middle + 1, 3, z, Direction.WEST, loot("train_wreck"));
            }
        }
        put(TRACK, 3, 1, Blocks.REDSTONE_LAMP);
        put(TRACK + 1, 5, 6, Blocks.CAMPFIRE);
        text(TRACK, 2, 2, Direction.NORTH, Component.literal("No. " + (100 + random.nextInt(900))), 1.6f);
    }

    // Leans to one side as it goes, and has a wide door in the middle
    private void boxcar(int x0, int z0, int length, double slope, Block paint) {
        for (int i = 0; i <= length; i++) {
            int middle = x0 + (int) Math.round(i * slope), z = z0 + i;
            boolean end = i == 0 || i == length;
            for (int dx = -2; dx <= 2; dx++) {
                int x = middle + dx;
                boolean side = Math.abs(dx) == 2;
                put(x, 1, z, i == 1 || i == length - 1 ? Blocks.COAL_BLOCK : Blocks.DARK_OAK_PLANKS);
                for (int y = 2; y <= 4; y++) {
                    boolean door = side && Math.abs(i - length / 2) <= 1 && y <= 3;
                    boolean wall = (side || end) && !door && !isHole(x, y, z, 0.17f);
                    put(x, y, z, wall ? (i % 3 == 0 ? Blocks.STRIPPED_DARK_OAK_LOG : paint).defaultBlockState() : AIR);
                }
                if (!isHole(x, 5, z, 0.2f)) put(x, 5, z, Blocks.POLISHED_DEEPSLATE_SLAB);
            }
        }
        int back = x0 + (int) Math.round((length - 1) * slope);
        chest(back, 2, z0 + length - 1, Direction.NORTH, loot("train_wreck"));
        put(back - 1, 2, z0 + length - 1, Blocks.BARREL);
        put(x0, 2, z0 + 1, Blocks.HAY_BLOCK);
    }

    // Across the track, leaking
    private void tankCar() {
        int y0 = 3, z0 = 30;
        for (int x = 9; x <= 20; x++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    double distance = Math.sqrt(dy * dy + dz * dz);
                    if (distance > 2.4) continue;
                    boolean cap = x == 9 || x == 20;
                    if (cap && distance > 1.5) continue;
                    boolean shell = cap || distance > 1.5;
                    if (shell && !isHole(x, y0 + dy, z0 + dz, 0.18f)) put(x, y0 + dy, z0 + dz, x % 5 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.WHITE_TERRACOTTA);
                }
            }
        }
        for (int x = 6; x <= 19; x++) {
            for (int z = 26; z <= 36; z++) {
                double away = Math.hypot((x - 13) / 1.4, z - 32) + smooth(x, 5, z, 3) * 2;
                if (away < 5) put(x, 0, z, RegionBlocks.TOXIC_SLUDGE.get());
            }
        }
        for (int[] at : new int[][]{{8, 33}, {10, 34}, {11, 34}, {15, 34}, {17, 35}, {7, 28}}) put(at[0], 1, at[1], RegionBlocks.WASTE_BARREL.get());
        text(14.5, 3, 28, Direction.NORTH, Component.literal("TOXIC").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.BOLD), 3);
    }

    // Still on the track, with its front torn open
    private void passengerCar() {
        for (int z = 35; z <= 45; z++) {
            for (int dx = -2; dx <= 2; dx++) {
                int x = TRACK + dx;
                boolean side = Math.abs(dx) == 2;
                put(x, 1, z, z == 36 || z == 44 ? Blocks.COAL_BLOCK : Blocks.SMOOTH_STONE);
                for (int y = 2; y <= 4; y++) {
                    boolean wall = side || z == 45;
                    if (!wall || z < 37 && hash(x, y, z) < 0.5f || isHole(x, y, z, 0.12f)) put(x, y, z, AIR);
                    else put(x, y, z, y == 3 && z % 3 != 0 ? Blocks.GRAY_STAINED_GLASS : y == 4 ? Blocks.GREEN_TERRACOTTA : Blocks.LIGHT_GRAY_CONCRETE);
                }
                if (!isHole(x, 5, z, z < 38 ? 0.45f : 0.15f)) put(x, 5, z, Blocks.GREEN_TERRACOTTA);
            }
            if (z % 2 == 0 && z > 36 && z < 44) {
                for (int dx : new int[]{-1, 1}) stairs(TRACK + dx, 2, z, Blocks.WARPED_STAIRS, Direction.SOUTH);
            }
        }
        for (int dx = -1; dx <= 1; dx++) put(TRACK + dx, 1, 34, Blocks.COBBLESTONE_SLAB);
        chest(TRACK, 2, 44, Direction.NORTH, loot("motel"));
    }
}
