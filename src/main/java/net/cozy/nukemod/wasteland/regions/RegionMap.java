package net.cozy.nukemod.wasteland.regions;

import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;

/** Decides where the regions of a world are. There is at most one in every square of the map. */
final class RegionMap {

    // --- Tune these to taste, in blocks ---
    private static final int CELL = 1000;
    private static final float CHANCE = 0.9f;
    private static final int MIN_RADIUS = 250;
    private static final int MAX_RADIUS = 380;
    private static final int WARP = 60; // how far the edges wander

    /** The land around x, z. */
    record Area(Region region, int x, int z, int radius) {
    }

    private record Cell(int x, int z) {
    }

    private final long seed;
    private final BiFunction<Integer, Integer, Holder<Biome>> land; // what would be there otherwise
    private final Map<Cell, Optional<Area>> areas = new ConcurrentHashMap<>();

    RegionMap(long seed, BiFunction<Integer, Integer, Holder<Biome>> land) {
        this.seed = seed;
        this.land = land;
    }

    /** The region in the same square of the map as this place, or null. */
    @Nullable
    Area nearest(int x, int z) {
        return areas.computeIfAbsent(new Cell(Math.floorDiv(x, CELL), Math.floorDiv(z, CELL)), this::create).orElse(null);
    }

    @Nullable
    Region at(int x, int z) {
        Area area = nearest(x, z);
        if (area == null) return null;
        double distance = Math.hypot(x - area.x, z - area.z);
        if (distance > area.radius + WARP) return null;
        if (distance < area.radius - WARP) return area.region;
        return distance < area.radius + edge(x, z) * WARP ? area.region : null;
    }

    // From -1 to 1
    @SuppressWarnings("deprecation")
    private static double edge(int x, int z) {
        return Mth.clamp(Biome.BIOME_INFO_NOISE.getValue(x * 0.011, z * 0.011, false) * 0.75
                + Biome.BIOME_INFO_NOISE.getValue(x * 0.05, z * 0.05, false) * 0.25, -1, 1);
    }

    private Optional<Area> create(Cell cell) {
        RandomSource random = RandomSource.create(Mth.getSeed(cell.x, 731, cell.z) ^ seed);
        random.nextLong(); // the first number after such a seed isn't very random
        if (random.nextFloat() > CHANCE) return Optional.empty();
        int radius = Mth.nextInt(random, MIN_RADIUS, MAX_RADIUS);
        int margin = radius + WARP + 8;
        int x = cell.x * CELL + Mth.nextInt(random, margin, CELL - margin);
        int z = cell.z * CELL + Mth.nextInt(random, margin, CELL - margin);
        return Optional.of(new Area(pick(land.apply(x, z), random), x, z, radius));
    }

    // Usually one that suits the climate
    private static Region pick(Holder<Biome> land, RandomSource random) {
        if (random.nextFloat() < 0.6f) {
            if (land.is(net.minecraft.tags.BiomeTags.IS_FOREST) || land.is(net.minecraft.tags.BiomeTags.IS_TAIGA)) return Region.BURNED_FOREST;
            if (land.is(net.minecraftforge.common.Tags.Biomes.IS_DESERT) || land.is(net.minecraft.tags.BiomeTags.IS_SAVANNA)) return Region.GLASSED_DESERT;
            if (land.is(net.minecraft.tags.BiomeTags.IS_JUNGLE) || land.is(net.minecraftforge.common.Tags.Biomes.IS_SWAMP)) return Region.TOXIC_SWAMP;
        }
        return Region.values()[random.nextInt(Region.values().length)];
    }
}
