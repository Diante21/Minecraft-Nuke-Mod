package net.cozy.nukemod.wasteland.ruins;

import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Lays out a city's metro: one long line under a street and, where it fits, a second one across it. */
final class MetroPlan {

    // --- Tune this to taste ---
    private static final int STATION_EVERY = 3; // blocks of the city between stations

    private static final int PITCH = StreetCell.PITCH;

    /** Cells first to last of one street. Cell c lies between the crossings c and c + 1. */
    private record Line(boolean alongX, int street, int first, int last) {
        int length() {
            return last - first + 1;
        }

        boolean reaches(int crossing) {
            return crossing >= first && crossing <= last + 1;
        }
    }

    private final StructurePiecesBuilder builder;
    private final RandomSource random;
    private final boolean[][] used;
    private final int minX, ground, minZ;

    private final Map<Long, Integer> crossings = new HashMap<>(); // the open sides of each
    private final List<MetroPiece.Style> styles = new ArrayList<>();
    private int nextName;

    /** Where the metro ended up, for what comes above it. */
    final Set<StreetCell> stations = new HashSet<>(), tunnels = new HashSet<>();

    MetroPlan(StructurePiecesBuilder builder, RandomSource random, boolean[][] used, int minX, int ground, int minZ) {
        this.builder = builder;
        this.random = random;
        this.used = used;
        this.minX = minX;
        this.ground = ground;
        this.minZ = minZ;
        this.nextName = random.nextInt(MetroBuilder.STATION_NAMES.length);
    }

    void addPieces() {
        Line main = null;
        for (boolean alongX : new boolean[]{false, true}) {
            for (int street = 1; street < used.length; street++) main = better(main, longest(alongX, street));
        }
        if (main == null) return;
        Line second = null;
        for (int street = 1; street < used.length; street++) {
            Line line = longest(!main.alongX, street);
            if (line != null && main.reaches(street) && line.reaches(main.street)) second = better(second, line);
        }

        addLine(main, 0, stations(main));
        if (second != null) {
            // Two stations around the same crossing would run into each other
            List<Integer> stations = stations(second);
            int before = main.street - 1, after = main.street;
            stations.replaceAll(cell -> cell == before ? cell - 1 : cell == after ? cell + 1 : cell);
            Line line = second;
            stations.removeIf(cell -> cell < line.first || cell > line.last);
            addLine(second, 1, stations);
        }
        crossings.forEach((key, sides) -> builder.addPiece(new MetroPiece(MetroPiece.Kind.CROSSING, false,
                minX + (int) (key >> 32) * PITCH, ground, minZ + key.intValue() * PITCH, random.nextLong(), 0, sides)));
    }

    private boolean isUsed(int i, int j) {
        return i >= 0 && j >= 0 && i < used.length && j < used.length && used[i][j];
    }

    private boolean isStreet(boolean alongX, int street, int cell) {
        return alongX ? isUsed(cell, street - 1) || isUsed(cell, street) : isUsed(street - 1, cell) || isUsed(street, cell);
    }

    // The longest unbroken part of a street, or null if it is too short
    private Line longest(boolean alongX, int street) {
        Line best = null;
        int first = 0;
        for (int cell = 0; cell <= used.length; cell++) {
            if (cell < used.length && isStreet(alongX, street, cell)) continue;
            if (cell - first >= 2 && (best == null || cell - first > best.length())) best = new Line(alongX, street, first, cell - 1);
            first = cell + 1;
        }
        return best;
    }

    // The longer one, or the one nearest to the middle of the city
    private Line better(Line a, Line b) {
        if (a == null || b == null) return a == null ? b : a;
        if (a.length() != b.length()) return a.length() > b.length() ? a : b;
        return Math.abs(a.street * 2 - used.length) <= Math.abs(b.street * 2 - used.length) ? a : b;
    }

    private static List<Integer> stations(Line line) {
        List<Integer> stations = new ArrayList<>();
        for (int cell = line.first + (line.length() - 1) % STATION_EVERY / 2; cell <= line.last; cell += STATION_EVERY) stations.add(cell);
        return stations;
    }

    private void addLine(Line line, int number, List<Integer> stations) {
        for (int cell = line.first; cell <= line.last; cell++) {
            StreetCell place = new StreetCell(line.alongX, line.street, cell);
            int x = place.x(minX), z = place.z(minZ);
            boolean station = stations.contains(cell);
            (station ? this.stations : tunnels).add(place);
            builder.addPiece(new MetroPiece(station ? MetroPiece.Kind.STATION : MetroPiece.Kind.TUNNEL, line.alongX, x, ground, z,
                    random.nextLong(), number, station ? MetroPiece.stationDetail(nextStyle(), nextName++ % MetroBuilder.STATION_NAMES.length) : 0));
            open(line, cell, line.alongX ? Direction.EAST : Direction.SOUTH);
            open(line, cell + 1, line.alongX ? Direction.WEST : Direction.NORTH);
        }
    }

    private void open(Line line, int crossing, Direction side) {
        long i = line.alongX ? crossing : line.street, j = line.alongX ? line.street : crossing;
        crossings.merge(i << 32 | j, 1 << side.get2DDataValue(), (a, b) -> a | b);
    }

    // All different before any comes back
    private MetroPiece.Style nextStyle() {
        if (styles.isEmpty()) styles.addAll(List.of(MetroPiece.Style.values()));
        return styles.remove(random.nextInt(styles.size()));
    }
}
