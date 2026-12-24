package net.cozy.nukemod.wasteland.ruins;

import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.ArrayList;
import java.util.List;

/**
 * The plan of one highway: where it runs, how high, and what stands along it. The road is a line of
 * stations one block apart. Places on it are given as the distance along the road, and the distance
 * to the right of its middle when driving from the first city to the second.
 */
final class Highway {

    enum Mode { LAND, BRIDGE, TUNNEL }

    record Car(double along, double right, double turn, int color, boolean bus) {
    }

    /** A post with a sign. Forward signs are for traffic on its way to the second city. */
    record Sign(int along, boolean forward, boolean welcome) {
    }

    // --- Tune these to taste, in blocks ---
    static final double HALF_WIDTH = 5.5;
    static final int GATE_SIGN = 8;                     // the sign over the road where it leaves town
    static final int PILLAR_SPACING = 18;
    static final int POLE_SPACING = 26;
    private static final int STRAIGHT = 14;             // in line with the city street
    private static final int SIGN_SPACING = 170;
    private static final double SLOPE = 0.2;            // height per block, in steps of half a block
    private static final int SAMPLE = 8;                // the land is measured this often
    private static final int SMOOTHING = 20;
    private static final int BRIDGE_HEIGHT = 5;         // lower than this it runs on a bank of earth
    private static final int OVER_WATER = 5;
    private static final int TUNNEL_DEPTH = 10;         // shallower than this the hill is cut open
    private static final double[] BENDS = {0, 0.07, -0.07, 0.14, -0.14, 0.2, -0.2};

    final HighwayNetwork.City from;
    final HighwayNetwork.City to;
    final long seed;
    final int length;                                   // number of stations
    private final double[] x, z, y;
    private final Mode[] modes;
    private int minX = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;

    final List<Car> cars = new ArrayList<>();
    final List<Integer> chests = new ArrayList<>();
    final List<Sign> signs = new ArrayList<>();

    private record Gate(double x, double z, Direction out) {
    }

    Highway(long worldSeed, HighwayNetwork.City from, HighwayNetwork.City to, HighwayNetwork.Terrain terrain) {
        this.from = from;
        this.to = to;
        this.seed = worldSeed ^ from.chunk().toLong() * 31 ^ to.chunk().toLong();
        Gate start = findGate(from, to);
        Gate end = findGate(to, from);

        double[][] best = null;
        double lowest = Double.MAX_VALUE;
        for (double bend : BENDS) {
            double[][] route = route(start, end, bend);
            double cost = cost(route, terrain, Math.max(from.ground(), to.ground())) * (1 + Math.abs(bend));
            if (cost < lowest) {
                lowest = cost;
                best = route;
            }
        }
        x = best[0];
        z = best[1];
        length = x.length;
        for (int i = 0; i < length; i++) {
            minX = Math.min(minX, Mth.floor(x[i]));
            maxX = Math.max(maxX, Mth.ceil(x[i]));
            minZ = Math.min(minZ, Mth.floor(z[i]));
            maxZ = Math.max(maxZ, Mth.ceil(z[i]));
        }

        double[] land = measure(terrain);
        boolean[] water = new boolean[length];
        for (int i = 0; i < length; i++) water[i] = land[i] < terrain.seaLevel() - 0.5;
        y = heights(land, water, terrain.seaLevel());
        modes = modes(land, water);
        furnish();
    }

    // ---------------------------------------------------------------- route

    // The end of a street on the side that faces the other city, with nothing of the city beyond it
    private static Gate findGate(HighwayNetwork.City city, HighwayNetwork.City other) {
        int dx = other.x() - city.x(), dz = other.z() - city.z();
        Direction out = Direction.getNearest(dx, 0, dz);
        Direction side = out.getClockWise();
        double slant = (dx * side.getStepX() + dz * side.getStepZ()) / (double) Math.max(1, Math.abs(dx * out.getStepX() + dz * out.getStepZ()));

        BoundingBox best = null;
        double closest = Double.MAX_VALUE;
        for (BoundingBox crossing : city.crossings()) {
            int half = RuinsStructure.ROAD / 2;
            int x = crossing.minX() + half, z = crossing.minZ() + half;
            boolean blocked = city.pieces().stream().anyMatch(piece -> piece != crossing && isBeyond(piece, x, z, out));
            if (blocked) continue;
            double outward = (x - city.x()) * out.getStepX() + (z - city.z()) * out.getStepZ();
            double sideways = (x - city.x()) * side.getStepX() + (z - city.z()) * side.getStepZ();
            double miss = Math.abs(sideways - slant * outward);
            if (miss < closest) {
                closest = miss;
                best = crossing;
            }
        }
        if (best == null) throw new IllegalStateException("A city without a way out");
        int half = RuinsStructure.ROAD / 2;
        return new Gate(best.minX() + half + out.getStepX() * (half + 1), best.minZ() + half + out.getStepZ() * (half + 1), out);
    }

    private static boolean isBeyond(BoundingBox piece, int x, int z, Direction out) {
        int margin = 7;
        boolean inLine = out.getAxis() == Direction.Axis.X
                ? piece.minZ() <= z + margin && piece.maxZ() >= z - margin
                : piece.minX() <= x + margin && piece.maxX() >= x - margin;
        if (!inLine) return false;
        return switch (out) {
            case EAST -> piece.minX() > x + 3;
            case WEST -> piece.maxX() < x - 3;
            case SOUTH -> piece.minZ() > z + 3;
            default -> piece.maxZ() < z - 3;
        };
    }

    // Straight out of both cities with a curve in between, as points one block apart
    private static double[][] route(Gate start, Gate end, double bend) {
        double ax = start.x + start.out.getStepX() * STRAIGHT, az = start.z + start.out.getStepZ() * STRAIGHT;
        double bx = end.x + end.out.getStepX() * STRAIGHT, bz = end.z + end.out.getStepZ() * STRAIGHT;
        double dx = bx - ax, dz = bz - az;
        double distance = Math.hypot(dx, dz);
        double pull = distance * 0.35;

        List<double[]> points = new ArrayList<>();
        points.add(new double[]{start.x, start.z});
        int steps = Math.max(8, (int) (distance * 2));
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps, u = 1 - t;
            double p0 = u * u * u, p1 = 3 * u * u * t, p2 = 3 * u * t * t, p3 = t * t * t;
            double wave = Math.sin(Math.PI * t);
            double shift = bend * wave * wave;
            points.add(new double[]{
                    p0 * ax + p1 * (ax + start.out.getStepX() * pull) + p2 * (bx + end.out.getStepX() * pull) + p3 * bx - dz * shift,
                    p0 * az + p1 * (az + start.out.getStepZ() * pull) + p2 * (bz + end.out.getStepZ() * pull) + p3 * bz + dx * shift});
        }
        points.add(new double[]{end.x, end.z});

        double total = 0;
        for (int i = 1; i < points.size(); i++) total += distance(points.get(i - 1), points.get(i));
        int count = Math.max(2, (int) Math.round(total) + 1);
        double[][] result = new double[2][count];
        double spacing = total / (count - 1), passed = 0;
        int next = 1;
        for (int i = 0; i < count; i++) {
            double at = i * spacing;
            while (next < points.size() - 1 && passed + distance(points.get(next - 1), points.get(next)) < at) {
                passed += distance(points.get(next - 1), points.get(next));
                next++;
            }
            double part = Mth.clamp((at - passed) / Math.max(1e-6, distance(points.get(next - 1), points.get(next))), 0, 1);
            result[0][i] = Mth.lerp(part, points.get(next - 1)[0], points.get(next)[0]);
            result[1][i] = Mth.lerp(part, points.get(next - 1)[1], points.get(next)[1]);
        }
        return result;
    }

    private static double distance(double[] a, double[] b) {
        return Math.hypot(b[0] - a[0], b[1] - a[1]);
    }

    // How much bridge, climbing and digging a route takes
    private static double cost(double[][] route, HighwayNetwork.Terrain terrain, int cityHeight) {
        double cost = 10;
        int last = cityHeight;
        for (int i = 0; i < route[0].length; i += SAMPLE * 2) {
            int x = Mth.floor(route[0][i]), z = Mth.floor(route[1][i]);
            int height = terrain.height(x, z);
            if (height < terrain.seaLevel()) cost += 4;
            cost += Math.abs(height - last) * 0.5 + Math.max(0, height - cityHeight - 15) * 0.3;
            if (terrain.nearVillage(x, z, 5)) cost += 12;
            last = height;
        }
        return cost;
    }

    // ---------------------------------------------------------------- height

    // Water counts as a block below the usual surface, see the callers
    private double[] measure(HighwayNetwork.Terrain terrain) {
        int count = (length - 1) / SAMPLE + 2;
        double[] samples = new double[count];
        for (int i = 0; i < count; i++) {
            int at = Math.min(i * SAMPLE, length - 1);
            samples[i] = terrain.height(Mth.floor(x[at] + 0.5), Mth.floor(z[at] + 0.5));
        }
        double[] land = new double[length];
        for (int i = 0; i < length; i++) {
            land[i] = Mth.lerp(i % SAMPLE / (double) SAMPLE, samples[i / SAMPLE], samples[i / SAMPLE + 1]);
        }
        return land;
    }

    private double[] heights(double[] land, boolean[] water, int seaLevel) {
        double[] wanted = new double[length];
        double sum = 0;
        double[] sums = new double[length + 1];
        for (int i = 0; i < length; i++) {
            sum += Math.max(land[i], water[i] ? seaLevel + OVER_WATER : seaLevel);
            sums[i + 1] = sum;
        }
        for (int i = 0; i < length; i++) {
            int low = Math.max(0, i - SMOOTHING), high = Math.min(length, i + SMOOTHING + 1);
            wanted[i] = (sums[high] - sums[low]) / (high - low);
        }

        // Halfway between the lowest road that is never below the land and the highest that is never above it
        double slope = Math.max(SLOPE, Math.abs(from.ground() - to.ground()) / (double) Math.max(1, length - 2 * STRAIGHT));
        double[] over = wanted.clone(), under = wanted.clone(), bridge = new double[length];
        for (int i = 0; i < length; i++) bridge[i] = water[i] ? seaLevel + OVER_WATER : seaLevel;
        for (int i = 1; i < length; i++) {
            over[i] = Math.max(over[i], over[i - 1] - slope);
            under[i] = Math.min(under[i], under[i - 1] + slope);
            bridge[i] = Math.max(bridge[i], bridge[i - 1] - slope);
        }
        for (int i = length - 2; i >= 0; i--) {
            over[i] = Math.max(over[i], over[i + 1] - slope);
            under[i] = Math.min(under[i], under[i + 1] + slope);
            bridge[i] = Math.max(bridge[i], bridge[i + 1] - slope);
        }
        double[] result = new double[length];
        for (int i = 0; i < length; i++) {
            double height = Math.max((over[i] + under[i]) / 2, bridge[i]);
            double fromStart = slope * Math.max(0, i - STRAIGHT), fromEnd = slope * Math.max(0, length - 1 - i - STRAIGHT);
            height = Mth.clamp(height, from.ground() - fromStart, from.ground() + fromStart);
            result[i] = Mth.clamp(height, to.ground() - fromEnd, to.ground() + fromEnd);
        }
        return result;
    }

    private Mode[] modes(double[] land, boolean[] water) {
        Mode[] result = new Mode[length];
        for (int i = 0; i < length; i++) {
            boolean nearCity = i < STRAIGHT || i >= length - STRAIGHT;
            result[i] = nearCity ? Mode.LAND : land[i] - y[i] >= TUNNEL_DEPTH ? Mode.TUNNEL
                    : water[i] || y[i] - land[i] >= BRIDGE_HEIGHT ? Mode.BRIDGE : Mode.LAND;
        }
        replaceShort(result, Mode.LAND, 12);
        replaceShort(result, Mode.TUNNEL, 14);
        return result;
    }

    // Joins bridges or tunnels with only a little land in between, and drops tunnels that are too short
    private static void replaceShort(Mode[] modes, Mode mode, int shortest) {
        for (int start = 0; start < modes.length; ) {
            int end = start;
            while (end < modes.length && modes[end] == modes[start]) end++;
            if (modes[start] == mode && end - start < shortest && start > 0 && end < modes.length) {
                Mode other = mode == Mode.TUNNEL ? Mode.LAND : modes[start - 1] == modes[end] ? modes[end] : mode;
                for (int i = start; i < end; i++) modes[i] = other;
            }
            start = end;
        }
    }

    // ---------------------------------------------------------------- what stands along the road

    private void furnish() {
        RandomSource random = RandomSource.create(seed);
        for (int at = 26 + random.nextInt(20); at < length - 26; at += 16 + random.nextInt(48)) {
            boolean open = true;
            for (int i = at - 14; i <= at + 14; i++) open &= mode(i) == Mode.LAND;
            if (open && random.nextFloat() < 0.16f) {
                pileUp(random, at);
                at += 14;
                continue;
            }
            boolean bus = random.nextFloat() < 0.12f;
            double lane = random.nextBoolean() ? 2.6 : -2.6;
            double turn = (random.nextDouble() - 0.5) * (bus ? 0.25 : 0.9);
            // Some made it onto the shoulder
            if (open && !bus && random.nextFloat() < 0.25f) lane *= 2.3;
            cars.add(new Car(at, lane, turn, random.nextInt(StructureCanvas.CAR_COLORS.length), bus));
        }

        signs.add(new Sign(GATE_SIGN, true, false));
        signs.add(new Sign(length - 1 - GATE_SIGN, false, false));
        addSign(STRAIGHT + 8, true);
        addSign(length - 1 - STRAIGHT - 8, false);
        for (int at = SIGN_SPACING / 2; at < length - 40; at += SIGN_SPACING) {
            addSign(at, true);
            addSign(at + 12, false);
        }
        addWelcome(length - 1 - STRAIGHT - 8, true);
        addWelcome(STRAIGHT + 8, false);
    }

    private void pileUp(RandomSource random, int middle) {
        int count = 3 + random.nextInt(3);
        for (int i = 0; i < count; i++) {
            double right = (i % 2 == 0 ? 1 : -1) * (2 + random.nextDouble() * 2.2);
            cars.add(new Car(middle - 10 + 20.0 * i / (count - 1), right, (random.nextDouble() - 0.5) * 2.4,
                    random.nextInt(StructureCanvas.CAR_COLORS.length), false));
        }
        chests.add(middle + 3);
    }

    // Moves a sign along until it is on solid ground
    private void addSign(int at, boolean forward) {
        for (int i = at; i < Math.min(at + 60, length - STRAIGHT); i++) {
            if (mode(i) != Mode.LAND) continue;
            signs.add(new Sign(i, forward, false));
            return;
        }
    }

    private void addWelcome(int at, boolean forward) {
        if (mode(at) == Mode.LAND) signs.add(new Sign(at, forward, true));
    }

    // ---------------------------------------------------------------- questions

    boolean touches(int x0, int z0, int x1, int z1) {
        return minX <= x1 && maxX >= x0 && minZ <= z1 && maxZ >= z0;
    }

    boolean isNear(int px, int pz, int distance) {
        if (!touches(px - distance, pz - distance, px + distance, pz + distance)) return false;
        for (int i = 0; i < length; i += 2) {
            if (Math.hypot(x[i] - px, z[i] - pz) <= distance) return true;
        }
        return false;
    }

    /** True if the middle of the road runs through this area. */
    boolean crosses(int x0, int z0, int x1, int z1) {
        if (!touches(x0, z0, x1, z1)) return false;
        for (int i = 0; i < length; i++) {
            if (x[i] >= x0 && x[i] <= x1 && z[i] >= z0 && z[i] <= z1) return true;
        }
        return false;
    }

    /** Stations that are at most this far from the box: the first and the one after the last, or null. */
    int[] stationsNear(int x0, int z0, int x1, int z1, int margin) {
        if (!touches(x0 - margin, z0 - margin, x1 + margin, z1 + margin)) return null;
        int first = -1, last = -1;
        for (int i = 0; i < length; i++) {
            if (x[i] < x0 - margin || x[i] > x1 + margin || z[i] < z0 - margin || z[i] > z1 + margin) continue;
            if (first < 0) first = i;
            last = i;
        }
        return first < 0 ? null : new int[]{first, last + 1};
    }

    double x(int i) {
        return x[Mth.clamp(i, 0, length - 1)];
    }

    double z(int i) {
        return z[Mth.clamp(i, 0, length - 1)];
    }

    /** Height of the road surface, in halves. A half is a slab on top. */
    double height(int i) {
        return Math.round(y[Mth.clamp(i, 0, length - 1)] * 2) / 2.0;
    }

    int deck(int i) {
        return Mth.floor(height(i));
    }

    Mode mode(int i) {
        return modes[Mth.clamp(i, 0, length - 1)];
    }

    // Direction of travel towards the second city
    double alongX(int i) {
        double dx = x(i + 2) - x(i - 2), dz = z(i + 2) - z(i - 2);
        return dx / Math.hypot(dx, dz);
    }

    double alongZ(int i) {
        double dx = x(i + 2) - x(i - 2), dz = z(i + 2) - z(i - 2);
        return dz / Math.hypot(dx, dz);
    }

    /** Block position next to station i, this far to the right of the middle. */
    int blockX(int i, double right) {
        return Mth.floor(x(i) - alongZ(i) * right + 0.5);
    }

    int blockZ(int i, double right) {
        return Mth.floor(z(i) + alongX(i) * right + 0.5);
    }

    /** Half the width of the road. It starts out as narrow as the city street. */
    double halfWidth(double along) {
        double fromCity = Math.max(0, Math.min(along, length - 1 - along));
        return Math.min(HALF_WIDTH, RuinsStructure.ROAD / 2.0 + fromCity / 6);
    }
}
