package net.cozy.nukemod.wasteland.ruins;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.labs.Signal;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;

/** Finds the hidden entrances of the secret labs, and the other places a tracker can lead to. */
public final class SecretLabs {

    /** How far to look, in blocks. */
    private static final int REACH = 2600, MAIN_REACH = 6000;
    private static final int CHUNK_TIMEOUT = 20; // seconds

    private record Lab(ChunkPos chunk, Signal signal, BlockPos entrance) {
    }

    // Per world and structure set, what is known about each chunk that could have one
    private static final Map<RandomState, Map<String, Map<Long, Optional<Lab>>>> KNOWN = new WeakHashMap<>();

    private SecretLabs() {
    }

    /**
     * Looks for the entrance of the nearest lab in the background, leaving out the ones given. The answer
     * comes on the server's own thread, and is null if there is none in reach.
     */
    public static void search(ServerLevel level, BlockPos from, Signal signal, long[] except, Consumer<BlockPos> answer) {
        CompletableFuture.supplyAsync(() -> findNearest(level, from, signal, except), Util.backgroundExecutor())
                .exceptionally(error -> {
                    NukeMod.LOGGER.error("Could not search for secret labs", error);
                    return null;
                })
                .thenAcceptAsync(answer, level.getServer());
    }

    // Slow the first time in an area, and waits for the server's thread: never call it from there
    @Nullable
    static BlockPos findNearest(ServerLevel level, BlockPos from, Signal signal, long[] except) {
        if (level.dimension() != Level.OVERWORLD) return null;
        StructureSet set = level.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).get(new ResourceLocation(NukeMod.MOD_ID, signal.set));
        if (set == null || !(set.placement() instanceof RandomSpreadStructurePlacement placement)) return null;
        Map<Long, Optional<Lab>> known;
        synchronized (KNOWN) {
            known = KNOWN.computeIfAbsent(level.getChunkSource().randomState(), key -> new ConcurrentHashMap<>())
                    .computeIfAbsent(signal.set, key -> new ConcurrentHashMap<>());
        }

        int square = placement.spacing() * 16;
        int last = (signal.set.equals("main_labs") ? MAIN_REACH : REACH) / square;
        BlockPos nearest = null;
        for (int ring = 0; ring <= last; ring++) {
            // Nothing in this ring can be closer than this
            if (nearest != null && (ring - 1) * square > distance(nearest, from)) break;
            List<Lab> labs = ring(level, placement, from, ring).parallelStream()
                    .map(chunk -> known.computeIfAbsent(chunk.toLong(), key -> predict(level, set, placement, chunk)))
                    .flatMap(Optional::stream)
                    .filter(lab -> lab.signal == signal && Arrays.stream(except).noneMatch(old -> old == lab.entrance.asLong()))
                    .sorted(Comparator.comparingDouble(lab -> distance(lab.entrance, from))).toList();
            for (Lab lab : labs) {
                if (nearest != null && distance(lab.entrance, from) >= distance(nearest, from)) break;
                if (!isThere(level, lab)) continue;
                nearest = lab.entrance;
                break;
            }
        }
        return nearest;
    }

    private static double distance(BlockPos a, BlockPos b) {
        return Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ());
    }

    // The chunks that could have a landmark, one for each square of the grid in this ring
    private static List<ChunkPos> ring(ServerLevel level, RandomSpreadStructurePlacement placement, BlockPos from, int ring) {
        List<ChunkPos> chunks = new ArrayList<>();
        for (int i = -ring; i <= ring; i++) {
            for (int j = -ring; j <= ring; j++) {
                if (Math.max(Math.abs(i), Math.abs(j)) != ring) continue;
                chunks.add(placement.getPotentialStructureChunk(level.getSeed(),
                        (from.getX() >> 4) + i * placement.spacing(), (from.getZ() >> 4) + j * placement.spacing()));
            }
        }
        return chunks;
    }

    private static Optional<Lab> predict(ServerLevel level, StructureSet set, RandomSpreadStructurePlacement placement, ChunkPos chunk) {
        StructureStart start = HighwayNetwork.predict(level, set, placement, chunk);
        if (start == null || !(start.getPieces().get(0) instanceof LandmarkPiece piece) || !piece.kind.isTracked()) return Optional.empty();
        return Optional.of(new Lab(chunk, Signal.valueOf(piece.kind.name()), piece.entrance()));
    }

    // Land that was explored before the labs were added to the mod doesn't have them
    private static boolean isThere(ServerLevel level, Lab lab) {
        Structure structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(lab.signal.structure());
        if (structure == null) return false;
        try {
            return level.getChunkSource().getChunkFuture(lab.chunk.x, lab.chunk.z, ChunkStatus.STRUCTURE_STARTS, true)
                    .get(CHUNK_TIMEOUT, TimeUnit.SECONDS).left()
                    .map(chunk -> chunk.getStartForStructure(structure))
                    .filter(StructureStart::isValid).isPresent();
        } catch (InterruptedException | ExecutionException | TimeoutException e) {
            return false;
        }
    }
}
