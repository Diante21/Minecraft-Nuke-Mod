package net.cozy.nukemod.wasteland.ruins;

import net.cozy.nukemod.NukeMod;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructureSets;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Knows which cities are joined by a highway. Everything follows from the world seed, so every chunk
 * works out the same roads by itself, long before the cities at either end exist.
 */
public final class HighwayNetwork {

    /** The longest gap a highway will cross, in blocks. */
    static final int MAX_LENGTH = 850;
    private static final int CELLS_AROUND = 3; // enough to find both ends of any highway passing by

    private static final ResourceKey<StructureSet> CITIES =
            ResourceKey.create(Registries.STRUCTURE_SET, new ResourceLocation(NukeMod.MOD_ID, "ruins"));
    private static final Map<RandomState, Optional<HighwayNetwork>> NETWORKS = new WeakHashMap<>();

    private record Cell(int x, int z) {
    }

    private record Link(City from, City to) {
    }

    private final long seed;
    private final Terrain terrain;
    private final StructureSet cities;
    private final RandomSpreadStructurePlacement placement;
    private final RandomSpreadStructurePlacement villages; // null if there are none

    private final Map<Cell, Optional<City>> cityAt = new ConcurrentHashMap<>();
    private final Map<Link, Highway> highways = new ConcurrentHashMap<>();
    private final Map<Cell, List<Highway>> near = new ConcurrentHashMap<>();

    private HighwayNetwork(ServerLevel level, StructureSet cities, RandomSpreadStructurePlacement placement) {
        this.seed = level.getSeed();
        this.terrain = new Terrain(level);
        this.cities = cities;
        this.placement = placement;
        StructureSet villageSet = level.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).get(BuiltinStructureSets.VILLAGES);
        this.villages = villageSet != null && villageSet.placement() instanceof RandomSpreadStructurePlacement spread ? spread : null;
    }

    /** The highways of a level, or null if it has no cities. */
    public static HighwayNetwork get(ServerLevel level) {
        synchronized (NETWORKS) {
            return NETWORKS.computeIfAbsent(level.getChunkSource().randomState(), key -> Optional.ofNullable(create(level))).orElse(null);
        }
    }

    // While structures are being placed there is no level to ask, only its random state
    static HighwayNetwork get(RandomState randomState) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        ServerLevel level = server == null ? null : server.overworld();
        return level != null && level.getChunkSource().randomState() == randomState ? get(level) : null;
    }

    private static HighwayNetwork create(ServerLevel level) {
        if (level != level.getServer().overworld()) return null;
        if (!level.getServer().getWorldData().worldGenOptions().generateStructures()) return null;
        // Superflat worlds have no cities, for example
        for (Holder<StructureSet> set : level.getChunkSource().getGeneratorState().possibleStructureSets()) {
            if (set.is(CITIES) && set.value().placement() instanceof RandomSpreadStructurePlacement placement) {
                return new HighwayNetwork(level, set.value(), placement);
            }
        }
        return null;
    }

    /** All highways that might come through the area around this chunk. */
    List<Highway> around(ChunkPos chunk) {
        Cell cell = new Cell(Math.floorDiv(chunk.x, placement.spacing()), Math.floorDiv(chunk.z, placement.spacing()));
        return near.computeIfAbsent(cell, this::findNear);
    }

    /** True if the middle of a highway is this close. */
    public boolean isNear(int x, int z, int distance) {
        for (Highway highway : around(new ChunkPos(x >> 4, z >> 4))) {
            if (highway.isNear(x, z, distance)) return true;
        }
        return false;
    }

    /** A city that people can point the way to. */
    public record Place(String name, int x, int z) {
    }

    /** The closest city at least 150 blocks away, or null. Slow the first time in an area. */
    public Place nearestCity(int x, int z) {
        City best = null;
        for (City city : citiesNear(x, z, 2)) {
            double distance = city.distance(x, z);
            if (distance > 150 && (best == null || distance < best.distance(x, z))) best = city;
        }
        return best == null ? null : new Place(best.name(), best.x(), best.z());
    }

    /** True if the middle of a city is this close. */
    public boolean isNearCity(int x, int z, int distance) {
        for (City city : citiesNear(x, z, 1)) {
            if (city.distance(x, z) < distance) return true;
        }
        return false;
    }

    private List<City> citiesNear(int x, int z, int cells) {
        int size = placement.spacing() * 16;
        int cellX = Math.floorDiv(x, size), cellZ = Math.floorDiv(z, size);
        List<City> result = new ArrayList<>();
        for (int i = cellX - cells; i <= cellX + cells; i++) {
            for (int j = cellZ - cells; j <= cellZ + cells; j++) city(i, j).ifPresent(result::add);
        }
        return result;
    }

    private List<Highway> findNear(Cell middle) {
        int size = placement.spacing() * 16;
        int minX = middle.x * size, minZ = middle.z * size;
        List<City> found = new ArrayList<>();
        for (int x = middle.x - CELLS_AROUND; x <= middle.x + CELLS_AROUND; x++) {
            for (int z = middle.z - CELLS_AROUND; z <= middle.z + CELLS_AROUND; z++) {
                // Looking for a city is slow, so skip those that are too far away in any case
                ChunkPos chunk = placement.getPotentialStructureChunk(seed, x * placement.spacing(), z * placement.spacing());
                double dx = Math.max(0, Math.max(minX - chunk.getMiddleBlockX(), chunk.getMiddleBlockX() - minX - size));
                double dz = Math.max(0, Math.max(minZ - chunk.getMiddleBlockZ(), chunk.getMiddleBlockZ() - minZ - size));
                if (Math.hypot(dx, dz) <= MAX_LENGTH + 40) city(x, z).ifPresent(found::add);
            }
        }
        List<Highway> result = new ArrayList<>();
        for (int i = 0; i < found.size(); i++) {
            for (int j = i + 1; j < found.size(); j++) {
                City from = found.get(i), to = found.get(j);
                if (!mayPass(from, to, minX, minZ, size) || !isJoined(from, to)) continue;
                Highway highway = highways.computeIfAbsent(new Link(from, to), link -> new Highway(seed, link.from, link.to, terrain));
                if (highway.touches(minX - 64, minZ - 64, minX + size + 64, minZ + size + 64)) result.add(highway);
            }
        }
        return List.copyOf(result);
    }

    // Cheap test on the straight line, with room for bends
    private static boolean mayPass(City from, City to, int minX, int minZ, int size) {
        double length = from.distance(to);
        if (length > MAX_LENGTH) return false;
        double halfDiagonal = size * 0.71;
        double px = minX + size / 2.0 - from.x(), pz = minZ + size / 2.0 - from.z();
        double dx = to.x() - from.x(), dz = to.z() - from.z();
        double t = Math.max(0, Math.min(1, (px * dx + pz * dz) / (length * length)));
        return Math.hypot(px - t * dx, pz - t * dz) < halfDiagonal + 180 + length * 0.2;
    }

    // Two cities are joined unless a third one is closer to both: the road goes through that one instead.
    // This connects everything within reach, without roads that cross or run side by side.
    private boolean isJoined(City from, City to) {
        double length = from.distance(to);
        int size = placement.spacing() * 16;
        for (int x = Math.floorDiv((int) (Math.max(from.x(), to.x()) - length), size); x * size <= Math.min(from.x(), to.x()) + length; x++) {
            for (int z = Math.floorDiv((int) (Math.max(from.z(), to.z()) - length), size); z * size <= Math.min(from.z(), to.z()) + length; z++) {
                City other = city(x, z).orElse(null);
                if (other == null || other == from || other == to) continue;
                if (other.distance(from) < length && other.distance(to) < length) return false;
            }
        }
        return true;
    }

    Optional<City> city(int cellX, int cellZ) {
        return cityAt.computeIfAbsent(new Cell(cellX, cellZ), cell -> Optional.ofNullable(findCity(cell)));
    }

    private City findCity(Cell cell) {
        ChunkPos chunk = placement.getPotentialStructureChunk(seed, cell.x * placement.spacing(), cell.z * placement.spacing());
        StructureStart start = predict(terrain.level, cities, placement, chunk);
        return start == null ? null : City.of(start, seed);
    }

    /**
     * Which structure of the set the world has at this chunk, or null, without generating anything. Goes through
     * the same steps as Minecraft does when it places one, see ChunkGenerator.createStructures.
     */
    static StructureStart predict(ServerLevel level, StructureSet set, RandomSpreadStructurePlacement placement, ChunkPos chunk) {
        long seed = level.getSeed();
        if (!placement.isStructureChunk(level.getChunkSource().getGeneratorState(), chunk.x, chunk.z)) return null;

        List<StructureSet.StructureSelectionEntry> options = new ArrayList<>(set.structures());
        int total = options.stream().mapToInt(StructureSet.StructureSelectionEntry::weight).sum();
        WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0));
        random.setLargeFeatureSeed(seed, chunk.x, chunk.z);
        while (!options.isEmpty()) {
            int roll = random.nextInt(total);
            int index = 0;
            while ((roll -= options.get(index).weight()) >= 0) index++;
            StructureSet.StructureSelectionEntry option = options.remove(index);
            total -= option.weight();

            Structure structure = option.structure().value();
            ChunkGenerator generator = level.getChunkSource().getGenerator();
            StructureStart start = structure.generate(level.registryAccess(), generator, generator.getBiomeSource(),
                    level.getChunkSource().randomState(), level.getStructureManager(), seed, chunk, 0, level, structure.biomes()::contains);
            if (start.isValid()) return start;
        }
        return null;
    }

    /** What the land looks like before anything is built on it. */
    final class Terrain {
        private final ServerLevel level;

        private Terrain(ServerLevel level) {
            this.level = level;
        }

        int seaLevel() {
            return level.getChunkSource().getGenerator().getSeaLevel();
        }

        /** Height of the top block, counting water. */
        int height(int x, int z) {
            return level.getChunkSource().getGenerator().getFirstOccupiedHeight(x, z,
                    net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG, level, level.getChunkSource().randomState());
        }

        /** True if there is a village within this many chunks, or might be. */
        boolean nearVillage(int x, int z, int chunks) {
            if (villages == null) return false;
            ChunkPos here = new ChunkPos(x >> 4, z >> 4);
            for (int dx = -chunks; dx <= chunks; dx += chunks) {
                for (int dz = -chunks; dz <= chunks; dz += chunks) {
                    if (villages.getPotentialStructureChunk(seed, here.x + dx, here.z + dz).getChessboardDistance(here) <= chunks) return true;
                }
            }
            return false;
        }
    }

    /** One end of a highway. */
    record City(ChunkPos chunk, String name, int ground, List<BoundingBox> pieces, List<BoundingBox> crossings) {

        private static final String[] FIRST = {"Ash", "Rust", "Grey", "Hollow", "Cinder", "Mercy", "Iron", "Dry", "Salt", "Last",
                "Oak", "Mill", "Black", "Fair", "Stone", "Crow", "Red", "Bright", "Cold", "Silver"};
        private static final String[] SECOND = {"ford", "ton", "field", "haven", "wood", "dale", "burg", "creek", "view", "port",
                "bridge", "ridge", "well", "gate", "mont"};

        private static City of(StructureStart start, long seed) {
            List<BoundingBox> pieces = new ArrayList<>(), crossings = new ArrayList<>();
            boolean tall = false;
            for (var piece : start.getPieces()) {
                if (piece instanceof UndergroundPiece) continue; // far below the roads
                pieces.add(piece.getBoundingBox());
                if (!(piece instanceof RuinPiece ruin)) continue;
                if (ruin.kind == RuinPiece.Kind.CROSSING) crossings.add(piece.getBoundingBox());
                if (ruin.kind == RuinPiece.Kind.OFFICE) tall = true;
            }
            if (crossings.isEmpty()) return null;

            WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0));
            random.setLargeFeatureWithSalt(seed, start.getChunkPos().x, start.getChunkPos().z, 5150);
            String name = FIRST[random.nextInt(FIRST.length)] + SECOND[random.nextInt(SECOND.length)] + (tall ? "" : " Acres");
            return new City(start.getChunkPos(), name, crossings.get(0).minY(), List.copyOf(pieces), List.copyOf(crossings));
        }

        int x() {
            return chunk.getMiddleBlockX();
        }

        int z() {
            return chunk.getMiddleBlockZ();
        }

        double distance(City other) {
            return distance(other.x(), other.z());
        }

        double distance(int x, int z) {
            return Math.hypot(x - x(), z - z());
        }

        // There is only ever one city in a chunk
        @Override
        public boolean equals(Object other) {
            return other instanceof City city && city.chunk.equals(chunk);
        }

        @Override
        public int hashCode() {
            return chunk.hashCode();
        }
    }
}
