package net.cozy.nukemod.wasteland.caves;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Decides where the irradiated caves of a world are. There is at most one patch in every square of the map. */
public final class CaveMap {

    // --- Tune these to taste, in blocks ---
    private static final int CELL = 420;
    private static final float CHANCE = 0.9f;
    private static final int MIN_RADIUS = 110;
    private static final int MAX_RADIUS = 155;
    private static final int WARP = 35;       // how far the edges wander
    private static final double DEPTH = 0.22; // how far below the surface. 1 is 128 blocks.

    private record Cell(int x, int z) {
    }

    private record Patch(int x, int z, int radius) {
    }

    private final long seed;
    private final SimplexNoise edge;
    private final Map<Cell, Optional<Patch>> patches = new ConcurrentHashMap<>();

    public CaveMap(long seed) {
        this.seed = seed;
        this.edge = new SimplexNoise(RandomSource.create(seed ^ 9173));
    }

    public boolean contains(int x, int y, int z, Climate.Sampler sampler) {
        Patch patch = patches.computeIfAbsent(new Cell(Math.floorDiv(x, CELL), Math.floorDiv(z, CELL)), this::create).orElse(null);
        if (patch == null) return false;
        double distance = Math.hypot(x - patch.x, z - patch.z);
        if (distance > patch.radius + WARP) return false;
        if (distance > patch.radius - WARP && distance > patch.radius + edge.getValue(x * 0.015, y * 0.015, z * 0.015) * WARP) return false;
        return sampler.depth().compute(new DensityFunction.SinglePointContext(x, y, z)) > DEPTH;
    }

    private Optional<Patch> create(Cell cell) {
        RandomSource random = RandomSource.create(Mth.getSeed(cell.x, 377, cell.z) ^ seed);
        random.nextLong(); // the first number after such a seed isn't very random
        if (random.nextFloat() > CHANCE) return Optional.empty();
        int radius = Mth.nextInt(random, MIN_RADIUS, MAX_RADIUS);
        int margin = radius + WARP + 4;
        return Optional.of(new Patch(cell.x * CELL + Mth.nextInt(random, margin, CELL - margin),
                cell.z * CELL + Mth.nextInt(random, margin, CELL - margin), radius));
    }
}
