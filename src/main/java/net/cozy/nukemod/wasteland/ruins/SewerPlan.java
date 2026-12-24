package net.cozy.nukemod.wasteland.ruins;

import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Lays out the sewers under a city or neighborhood: a maze below the streets that goes around the metro stations. */
final class SewerPlan {

    // --- Tune these to taste ---
    private static final float LOOPS = 0.3f;         // share of the streets that aren't needed to connect everything
    private static final float CUT = 0.3f;           // share of the maze that is left out again, at its dead ends
    private static final float ROOMS = 0.4f;         // share of the tunnels with a side room, where one fits
    private static final int MANHOLE_SPACING = 58;   // blocks

    /** A crossing of two streets. */
    private record Node(int i, int j) {
    }

    private final StructurePiecesBuilder builder;
    private final RandomSource random;
    private final boolean[][] used;
    private final int minX, ground, minZ;
    private final MetroPlan metro;

    private final List<SewerPiece.Room> rooms = new ArrayList<>();

    SewerPlan(StructurePiecesBuilder builder, RandomSource random, boolean[][] used, int minX, int ground, int minZ, MetroPlan metro) {
        this.builder = builder;
        this.random = random;
        this.used = used;
        this.minX = minX;
        this.ground = ground;
        this.minZ = minZ;
        this.metro = metro;
    }

    void addPieces() {
        List<StreetCell> cells = maze();
        if (cells.isEmpty()) return;
        StreetCell cistern = findCistern(cells);
        List<StreetCell> manholes = spread(cells, MANHOLE_SPACING);
        List<StreetCell> ladders = spread(cells.stream().filter(metro.tunnels::contains).toList(), MANHOLE_SPACING);

        Map<Node, Integer> crossings = new HashMap<>();
        for (StreetCell cell : cells) {
            int detail = (manholes.contains(cell) ? SewerPiece.MANHOLE : 0) | (ladders.contains(cell) ? SewerPiece.METRO_LADDER : 0);
            if (cell.equals(cistern)) {
                detail |= SewerPiece.CISTERN_DOOR;
            } else if (isUsed(cell.lotColumn(), cell.lotRow()) && !sameLot(cell, cistern) && random.nextFloat() < ROOMS) {
                detail |= nextRoom().ordinal() * SewerPiece.ROOM;
            }
            add(SewerPiece.Kind.TUNNEL, cell, detail);
            crossings.merge(start(cell), side(cell.alongX() ? Direction.EAST : Direction.SOUTH), (a, b) -> a | b);
            crossings.merge(end(cell), side(cell.alongX() ? Direction.WEST : Direction.NORTH), (a, b) -> a | b);
        }
        for (StreetCell station : metro.stations) {
            crossings.computeIfPresent(start(station), (node, sides) -> sides | side(station.alongX() ? Direction.EAST : Direction.SOUTH) << 4);
            crossings.computeIfPresent(end(station), (node, sides) -> sides | side(station.alongX() ? Direction.WEST : Direction.NORTH) << 4);
        }
        crossings.forEach((node, sides) -> builder.addPiece(new SewerPiece(SewerPiece.Kind.CROSSING, false,
                minX + node.i * StreetCell.PITCH, ground, minZ + node.j * StreetCell.PITCH, random.nextLong(), sides)));
        if (cistern != null) add(SewerPiece.Kind.CISTERN, cistern, 0); // last, as it opens the tunnel's wall
    }

    private void add(SewerPiece.Kind kind, StreetCell cell, int detail) {
        builder.addPiece(new SewerPiece(kind, cell.alongX(), cell.x(minX), ground, cell.z(minZ), random.nextLong(), detail));
    }

    private static int side(Direction direction) {
        return 1 << direction.get2DDataValue();
    }

    private static Node start(StreetCell cell) {
        return cell.alongX() ? new Node(cell.cell(), cell.street()) : new Node(cell.street(), cell.cell());
    }

    private static Node end(StreetCell cell) {
        return cell.alongX() ? new Node(cell.cell() + 1, cell.street()) : new Node(cell.street(), cell.cell() + 1);
    }

    private boolean isUsed(int i, int j) {
        return i >= 0 && j >= 0 && i < used.length && j < used.length && used[i][j];
    }

    // ---------------------------------------------------------------- the maze

    private List<StreetCell> maze() {
        List<StreetCell> streets = new ArrayList<>();
        for (boolean alongX : new boolean[]{false, true}) {
            for (int street = 0; street <= used.length; street++) {
                for (int cell = 0; cell < used.length; cell++) {
                    boolean exists = alongX ? isUsed(cell, street - 1) || isUsed(cell, street) : isUsed(street - 1, cell) || isUsed(street, cell);
                    StreetCell place = new StreetCell(alongX, street, cell);
                    if (exists && !metro.stations.contains(place)) streets.add(place);
                }
            }
        }
        shuffle(streets);

        // First what connects everything, and a few more so that there are ways around
        Map<Node, Node> groups = new HashMap<>();
        List<StreetCell> maze = new ArrayList<>();
        for (StreetCell street : streets) {
            Node a = group(groups, start(street)), b = group(groups, end(street));
            if (!a.equals(b)) groups.put(a, b);
            else if (random.nextFloat() >= LOOPS) continue;
            maze.add(street);
        }
        // Keep the largest part, if they don't all connect
        Map<Node, Integer> sizes = new HashMap<>();
        Node largest = null;
        for (StreetCell street : maze) {
            Node group = group(groups, start(street));
            sizes.merge(group, 1, Integer::sum);
            if (largest == null || sizes.get(group) > sizes.get(largest)) largest = group;
        }
        Node kept = largest;
        maze.removeIf(street -> !group(groups, start(street)).equals(kept));

        for (int cuts = (int) (maze.size() * CUT); cuts > 0; cuts--) {
            Map<Node, Integer> sides = new HashMap<>();
            for (StreetCell street : maze) {
                sides.merge(start(street), 1, Integer::sum);
                sides.merge(end(street), 1, Integer::sum);
            }
            List<StreetCell> ends = maze.stream().filter(street -> sides.get(start(street)) == 1 || sides.get(end(street)) == 1).toList();
            if (ends.isEmpty()) break;
            maze.remove(ends.get(random.nextInt(ends.size())));
        }
        return maze;
    }

    private static Node group(Map<Node, Node> groups, Node node) {
        while (groups.containsKey(node)) node = groups.get(node);
        return node;
    }

    private void shuffle(List<StreetCell> list) {
        for (int i = list.size() - 1; i > 0; i--) list.set(i, list.set(random.nextInt(i + 1), list.get(i)));
    }

    // ---------------------------------------------------------------- what is where

    // As many as fit with some distance between them. Always at least one.
    private List<StreetCell> spread(List<StreetCell> cells, int spacing) {
        List<StreetCell> chosen = new ArrayList<>();
        for (StreetCell cell : cells) {
            if (chosen.stream().allMatch(other -> Math.hypot(other.x(0) - cell.x(0), other.z(0) - cell.z(0)) >= spacing)) chosen.add(cell);
        }
        return chosen;
    }

    // Under a lot that no station reaches into
    private StreetCell findCistern(List<StreetCell> cells) {
        for (StreetCell cell : cells) {
            int i = cell.lotColumn(), j = cell.lotRow();
            if (!isUsed(i, j)) continue;
            Set<StreetCell> around = new HashSet<>(List.of(new StreetCell(false, i, j), new StreetCell(false, i + 1, j),
                    new StreetCell(true, j, i), new StreetCell(true, j + 1, i)));
            around.retainAll(metro.stations);
            int x = minX + RuinsStructure.ROAD + i * StreetCell.PITCH, z = minZ + RuinsStructure.ROAD + j * StreetCell.PITCH;
            boolean crater = builder.findCollisionPiece(new BoundingBox(x + 5, ground + 1, z + 5, x + 6, ground + 2, z + 6)) instanceof RuinPiece lot
                    && lot.kind == RuinPiece.Kind.CRATER;
            if (around.isEmpty() && !crater) return cell;
        }
        return null;
    }

    private static boolean sameLot(StreetCell a, StreetCell b) {
        return b != null && a.lotColumn() == b.lotColumn() && a.lotRow() == b.lotRow();
    }

    // All different before any comes back
    private SewerPiece.Room nextRoom() {
        if (rooms.isEmpty()) {
            rooms.addAll(List.of(SewerPiece.Room.values()));
            rooms.remove(SewerPiece.Room.NONE);
        }
        return rooms.remove(random.nextInt(rooms.size()));
    }
}
