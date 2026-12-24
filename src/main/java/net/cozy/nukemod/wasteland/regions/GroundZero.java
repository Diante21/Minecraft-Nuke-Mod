package net.cozy.nukemod.wasteland.regions;

import net.cozy.nukemod.wasteland.ruins.HighwayNetwork;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraftforge.server.ServerLifecycleHooks;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

/** The enormous crater in a glassed desert, where the bomb fell. */
public record GroundZero(int x, int z, int radius, int ground) {

    static final int RIM = 9;
    private static final int MIN_RADIUS = 36;
    private static final int MAX_RADIUS = 48;
    private static final int MAX_SLOPE = 26;
    private static final int TRIES = 30;
    private static final int CITY_DISTANCE = 170;

    private static final Map<RandomState, Map<RegionMap.Area, Optional<GroundZero>>> CRATERS = Collections.synchronizedMap(new WeakHashMap<>());

    int depth() {
        return radius / 3;
    }

    /** The crater of the glassed desert around here, or null. */
    @Nullable
    static GroundZero near(ServerLevel level, int x, int z) {
        RandomState state = level.getChunkSource().randomState();
        if (!(level.getChunkSource().getGenerator().getBiomeSource() instanceof RegionBiomeSource source)) return null;
        RegionMap.Area area = source.nearest(x, z, state.sampler());
        if (area == null || area.region() != Region.GLASSED_DESERT) return null;
        return CRATERS.computeIfAbsent(state, key -> new ConcurrentHashMap<>())
                .computeIfAbsent(area, key -> Optional.ofNullable(create(level, state, source, key))).orElse(null);
    }

    /** True if there is such a crater this close. Structures ask, before there is any land to look at. */
    public static boolean isNear(RandomState state, int x, int z, int distance) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        ServerLevel level = server == null ? null : server.overworld();
        if (level == null || level.getChunkSource().randomState() != state) return false;
        GroundZero crater = near(level, x, z);
        return crater != null && Math.hypot(crater.x - x, crater.z - z) < crater.radius + RIM + distance;
    }

    // Tries the middle of the region first, and then spots further and further away from it
    private static GroundZero create(ServerLevel level, RandomState state, RegionBiomeSource source, RegionMap.Area area) {
        RandomSource random = RandomSource.create(Mth.getSeed(area.x(), 5, area.z()));
        int radius = Mth.nextInt(random, MIN_RADIUS, MAX_RADIUS);
        double turn = random.nextDouble() * Math.PI;
        for (int i = 0; i < TRIES; i++) {
            double distance = area.radius() * 0.6 * Math.sqrt(i / (double) TRIES);
            int x = area.x() + (int) (Math.cos(turn + i * 2.4) * distance), z = area.z() + (int) (Math.sin(turn + i * 2.4) * distance);
            int ground = ground(level, state, source, x, z, radius);
            if (ground >= 0) return new GroundZero(x, z, radius, ground);
        }
        return null;
    }

    // Needs dry and fairly flat land, away from cities and roads. Returns -1 if it isn't.
    private static int ground(ServerLevel level, RandomState state, RegionBiomeSource source, int x, int z, int radius) {
        if (Region.of(source.getNoiseBiome(x >> 2, 20, z >> 2, state.sampler())) != Region.GLASSED_DESERT) return -1;
        HighwayNetwork highways = HighwayNetwork.get(level);
        if (highways != null && (highways.isNear(x, z, radius + RIM + 10) || highways.isNearCity(x, z, CITY_DISTANCE))) return -1;
        var generator = level.getChunkSource().getGenerator();
        int lowest = Integer.MAX_VALUE, highest = Integer.MIN_VALUE, sum = 0;
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                int height = generator.getFirstOccupiedHeight(x + i * radius, z + j * radius, Heightmap.Types.OCEAN_FLOOR_WG, level, state);
                lowest = Math.min(lowest, height);
                highest = Math.max(highest, height);
                if (lowest < level.getSeaLevel() - 1 || highest - lowest > MAX_SLOPE) return -1;
                sum += height;
            }
        }
        return sum / 9;
    }
}
