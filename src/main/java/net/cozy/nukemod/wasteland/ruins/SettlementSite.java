package net.cozy.nukemod.wasteland.ruins;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.wasteland.regions.GroundZero;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;

/** Looks for level ground beside a highway to put a settlement on, or anywhere if there is no highway. */
final class SettlementSite {

    // --- Tune these to taste, in blocks ---
    private static final int[] GAPS = {14, 25, 36};     // between the middle of the road and the wall
    private static final int SEARCH = 90;               // how far from the starting chunk the road may be
    private static final int FARTHEST = 110;            // Minecraft only looks for structures up to 8 chunks away
    private static final int CITY_DISTANCE = 150;
    private static final float WITHOUT_ROAD = 0.35f;
    private static final int TOWNS_APART = 70;
    private static final int WANDER = 70;               // how far from the starting chunk, without a road
    private static final int TRIES = 24;
    private static final int SAMPLES = 5;

    private static final int SIZE = LandmarkStructure.Kind.SETTLEMENT.size;

    private record Candidate(Highway highway, int station, int side, int gap) {
    }

    private SettlementSite() {
    }

    static Optional<Structure.GenerationStub> find(Structure.GenerationContext context) {
        HighwayNetwork network = HighwayNetwork.get(context.randomState());
        if (network == null) return Optional.empty();
        int startX = context.chunkPos().getMiddleBlockX(), startZ = context.chunkPos().getMiddleBlockZ();

        List<Highway> highways = network.around(context.chunkPos());
        List<Candidate> candidates = new ArrayList<>();
        for (Highway highway : highways) {
            for (int i = 40; i < highway.length - 40; i += 8) {
                if (Math.hypot(highway.x(i) - startX, highway.z(i) - startZ) > SEARCH || !isOnLand(highway, i)) continue;
                for (int gap : GAPS) {
                    candidates.add(new Candidate(highway, i, 1, gap));
                    candidates.add(new Candidate(highway, i, -1, gap));
                }
            }
        }
        if (candidates.isEmpty()) {
            if (context.random().nextFloat() > WITHOUT_ROAD) return Optional.empty();
            for (int i = 0; i < TRIES; i++) {
                int x = startX + context.random().nextInt(2 * WANDER + 1) - WANDER, z = startZ + context.random().nextInt(2 * WANDER + 1) - WANDER;
                if (!isClear(context, network, highways, x, z)) continue;
                Optional<Structure.GenerationStub> stub = stub(context, x, z, Rotation.getRandom(context.random()), null);
                if (stub.isPresent()) return stub;
            }
            return Optional.empty();
        }

        Collections.shuffle(candidates, new Random(context.random().nextLong()));
        int tries = 0;
        for (Candidate candidate : candidates) {
            Highway highway = candidate.highway;
            double awayX = -highway.alongZ(candidate.station) * candidate.side, awayZ = highway.alongX(candidate.station) * candidate.side;
            // A square takes up more room seen from its corner
            double distance = candidate.gap + SIZE / 2.0 * (Math.abs(awayX) + Math.abs(awayZ));
            int x = Mth.floor(highway.x(candidate.station) + awayX * distance), z = Mth.floor(highway.z(candidate.station) + awayZ * distance);
            if (Math.max(Math.abs(x - startX), Math.abs(z - startZ)) + SIZE / 2 > FARTHEST) continue;
            if (!isClear(context, network, highways, x, z)) continue;
            if (++tries > TRIES) break;
            Optional<Structure.GenerationStub> stub = stub(context, x, z, facing(-awayX, -awayZ), candidate);
            if (stub.isPresent()) return stub;
        }
        return Optional.empty();
    }

    private static boolean isOnLand(Highway highway, int station) {
        for (int i = station - 12; i <= station + 12; i += 3) {
            if (highway.mode(i) != Highway.Mode.LAND) return false;
        }
        return true;
    }

    // The front of a landmark is at z = 0, which is north before it is turned
    private static Rotation facing(double x, double z) {
        if (Math.abs(x) > Math.abs(z)) return x > 0 ? Rotation.CLOCKWISE_90 : Rotation.COUNTERCLOCKWISE_90;
        return z > 0 ? Rotation.CLOCKWISE_180 : Rotation.NONE;
    }

    private static boolean isClear(Structure.GenerationContext context, HighwayNetwork network, List<Highway> highways, int x, int z) {
        int reach = SIZE / 2 + 9;
        for (Highway highway : highways) {
            if (highway.crosses(x - reach, z - reach, x + reach, z + reach)) return false;
        }
        return !LandmarkStructure.isNearVillage(context, new ChunkPos(x >> 4, z >> 4))
                && !GroundZero.isNear(context.randomState(), x, z, SIZE)
                && !isNearOtherTown(context, x, z) && !network.isNearCity(x, z, CITY_DISTANCE) && !isNearLandmark(context, x, z)
                && !MainSite.isNear(context, x, z, SIZE);
    }

    static RandomSpreadStructurePlacement placement(Structure.GenerationContext context, String name) {
        StructureSet set = context.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).get(new ResourceLocation(NukeMod.MOD_ID, name));
        return set != null && set.placement() instanceof RandomSpreadStructurePlacement placement ? placement : null;
    }

    // Towns can end up far from where their search starts. If each one stays this much closer to its own
    // start than to any other, then no two of them are closer together than that.
    private static boolean isNearOtherTown(Structure.GenerationContext context, int x, int z) {
        RandomSpreadStructurePlacement placement = placement(context, "settlements");
        if (placement == null) return false;
        ChunkPos own = context.chunkPos();
        double distance = Math.hypot(own.getMiddleBlockX() - x, own.getMiddleBlockZ() - z);
        int step = placement.spacing();
        for (int dx = -2 * step; dx <= 2 * step; dx += step) {
            for (int dz = -2 * step; dz <= 2 * step; dz += step) {
                ChunkPos other = placement.getPotentialStructureChunk(context.seed(), own.x + dx, own.z + dz);
                if (!other.equals(own) && Math.hypot(other.getMiddleBlockX() - x, other.getMiddleBlockZ() - z) < distance + TOWNS_APART) return true;
            }
        }
        return false;
    }

    // Only where one might be, as finding out for sure takes long
    private static boolean isNearLandmark(Structure.GenerationContext context, int x, int z) {
        RandomSpreadStructurePlacement placement = placement(context, "landmarks");
        if (placement == null) return false;
        int step = placement.spacing();
        for (int dx = -step; dx <= step; dx += step) {
            for (int dz = -step; dz <= step; dz += step) {
                ChunkPos landmark = placement.getPotentialStructureChunk(context.seed(), (x >> 4) + dx, (z >> 4) + dz);
                int distance = Math.max(Math.abs(landmark.getMiddleBlockX() - x), Math.abs(landmark.getMiddleBlockZ() - z));
                if (distance < (SIZE + LandmarkStructure.Kind.VAULT.size) / 2 + 6) return true;
            }
        }
        return false;
    }

    private static Optional<Structure.GenerationStub> stub(Structure.GenerationContext context, int x, int z, Rotation rotation, Candidate road) {
        int minX = x - SIZE / 2, minZ = z - SIZE / 2;
        int[] heights = new int[SAMPLES * SAMPLES];
        for (int i = 0; i < heights.length; i++) {
            heights[i] = LandmarkStructure.groundHeight(context, minX + i / SAMPLES * (SIZE - 1) / (SAMPLES - 1), minZ + i % SAMPLES * (SIZE - 1) / (SAMPLES - 1));
            if (heights[i] < 0) return Optional.empty();
        }
        Arrays.sort(heights);
        int ground = heights[heights.length / 2];
        LandmarkStructure.Kind kind = LandmarkStructure.Kind.SETTLEMENT;
        if (heights[0] < ground - kind.maxDrop || heights[heights.length - 1] > ground + kind.maxRise) return Optional.empty();
        if (road != null && Math.abs(road.highway.deck(road.station) - ground) > 5) return Optional.empty();

        long seed = context.random().nextLong();
        return Optional.of(new Structure.GenerationStub(new BlockPos(x, ground, z), builder -> {
            LandmarkPiece town = new LandmarkPiece(kind, seed, rotation, minX, ground, minZ);
            if (road == null) {
                builder.addPiece(town);
                return;
            }
            BlockPos gate = LandmarkBuilder.rotate(SettlementBuilder.GATE, 0, SIZE, rotation).offset(minX, ground, minZ);
            int right = road.side * 5;
            BlockPos end = new BlockPos(road.highway.blockX(road.station, right), road.highway.deck(road.station), road.highway.blockZ(road.station, right));
            builder.addPiece(new SettlementPathPiece(seed, gate, end, road.highway.alongX(road.station), road.highway.alongZ(road.station)));
            builder.addPiece(town); // after the path, which would cut through the wall
        }));
    }
}
