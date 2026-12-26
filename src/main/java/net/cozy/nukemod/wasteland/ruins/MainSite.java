package net.cozy.nukemod.wasteland.ruins;

import net.cozy.nukemod.wasteland.regions.GroundZero;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

import java.util.Optional;

/**
 * Looks for a place for the main labs and Crane Tower. They are large and rare, so they search the land around
 * their starting chunk, and all other landmarks and settlements keep away from there.
 */
final class MainSite {

    // --- Tune these to taste, in blocks ---
    private static final int WANDER = 70;          // Minecraft only looks for structures up to 8 chunks away
    private static final int CITY_DISTANCE = 130;  // from the middle of a city to the nearest wall
    private static final int TRIES = 40;
    private static final int SAMPLES = 6;          // along each side

    private MainSite() {
    }

    /** True if something of this size in the middle of these coordinates could be in the way of one. */
    static boolean isNear(Structure.GenerationContext context, int x, int z, int size) {
        RandomSpreadStructurePlacement placement = SettlementSite.placement(context, "main_labs");
        if (placement == null) return false;
        int step = placement.spacing(), reach = WANDER + (MainLabBuilder.SIZE + size) / 2 + 6;
        for (int dx = -step; dx <= step; dx += step) {
            for (int dz = -step; dz <= step; dz += step) {
                ChunkPos chunk = placement.getPotentialStructureChunk(context.seed(), (x >> 4) + dx, (z >> 4) + dz);
                if (Math.max(Math.abs(chunk.getMiddleBlockX() - x), Math.abs(chunk.getMiddleBlockZ() - z)) < reach) return true;
            }
        }
        return false;
    }

    static Optional<Structure.GenerationStub> find(Structure.GenerationContext context, LandmarkStructure.Kind kind) {
        RandomSource random = context.random();
        HighwayNetwork network = HighwayNetwork.get(context.randomState());
        for (int i = 0; i < TRIES; i++) {
            int x = context.chunkPos().getMiddleBlockX() + random.nextInt(2 * WANDER + 1) - WANDER;
            int z = context.chunkPos().getMiddleBlockZ() + random.nextInt(2 * WANDER + 1) - WANDER;
            if (LandmarkStructure.isNearVillage(context, new ChunkPos(x >> 4, z >> 4)) || GroundZero.isNear(context.randomState(), x, z, kind.size)) continue;
            if (network != null && (network.isNearCity(x, z, CITY_DISTANCE + kind.size / 2) || network.isNear(x, z, kind.size * 3 / 4 + 8))) continue;
            for (Rotation rotation : Rotation.getShuffled(random)) {
                int minX = x - kind.size / 2, minZ = z - kind.size / 2;
                int ground = ground(context, kind, rotation, minX, minZ);
                if (ground < 0) continue;
                long seed = random.nextLong();
                return Optional.of(new Structure.GenerationStub(new BlockPos(x, ground, z),
                        builder -> builder.addPiece(new LandmarkPiece(kind, seed, rotation, minX, ground, minZ))));
            }
        }
        return Optional.empty();
    }

    // Height of the front door if the land around it is good, or -1
    private static int ground(Structure.GenerationContext context, LandmarkStructure.Kind kind, Rotation rotation, int minX, int minZ) {
        int ground = height(context, kind, rotation, minX, minZ, kind.doorX, kind.doorZ);
        if (ground < 0 || ground > 200) return -1;
        // The way to the door
        for (int distance = 2; distance <= 8; distance += 3) {
            int height = height(context, kind, rotation, minX, minZ, kind.doorX, -distance);
            if (height < 0 || Math.abs(height - ground) > 1 + distance / 3) return -1;
        }
        // Around the building above the ground
        int half = kind == LandmarkStructure.Kind.CRANE_TOWER ? kind.size / 2 : MainLabBuilder.HOUSE_HALF, back = kind.doorZ + 2 * half;
        for (int x = -half; x <= half; x += half) {
            for (int z = kind.doorZ; z <= back; z += half) {
                int height = height(context, kind, rotation, minX, minZ, kind.doorX + x, z);
                if (height < 0 || height < ground - 5 || height > ground + 6) return -1;
            }
        }
        // Lakes don't matter to a lab below them
        for (int i = 0; i < SAMPLES * SAMPLES; i++) {
            int height = LandmarkStructure.groundHeight(context, minX + i / SAMPLES * (kind.size - 1) / (SAMPLES - 1), minZ + i % SAMPLES * (kind.size - 1) / (SAMPLES - 1));
            if (height >= 0 && (height < ground - kind.maxDrop || height > ground + kind.maxRise)) return -1;
        }
        return ground;
    }

    private static int height(Structure.GenerationContext context, LandmarkStructure.Kind kind, Rotation rotation, int minX, int minZ, int x, int z) {
        BlockPos pos = LandmarkBuilder.rotate(x, z, kind.size, rotation);
        return LandmarkStructure.groundHeight(context, minX + pos.getX(), minZ + pos.getZ());
    }
}
