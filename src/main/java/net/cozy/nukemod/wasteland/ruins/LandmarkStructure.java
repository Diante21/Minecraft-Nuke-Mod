package net.cozy.nukemod.wasteland.ruins;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.cozy.nukemod.wasteland.WastelandWorldgen;
import net.cozy.nukemod.wasteland.regions.GroundZero;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BuiltinStructureSets;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/** A single place out in the wasteland, away from the cities. */
public class LandmarkStructure extends Structure {

    public enum Kind implements StringRepresentable {
        // width, how far it reaches below and above the ground, how far the land may rise or drop from there
        VAULT(46, VaultBuilder.DEPTH + 1, 8, 16, 8),
        RAIDER_CAMP(27, 0, 12, 7, 6),
        RADIO_TOWER(17, 0, 38, 5, 5),
        CRASHED_PLANE(37, 0, 14, 8, 6),
        DINER(25, 0, 12, 7, 6),
        BROKEN_HIGHWAY(46, 24, 14, 6, 20),
        SETTLEMENT(44, 0, 16, 8, 7),
        // Their pits don't count as depth, or the land would be levelled at the bottom of them
        MILITARY_BASE(48, 0, 16, 8, 7),
        POWER_PLANT(48, 0, 30, 8, 7),
        TRAIN_WRECK(46, 0, 12, 7, 6),
        MOTEL(42, 0, 14, 7, 6),
        // Only a hatch shows above the ground, so the land around it matters little
        AURELIAN_LAB(LabBuilder.SIZE, LabBuilder.DEPTH + 1, 7, 24, 12, LabBuilder.HATCH_X, LabBuilder.HATCH_Z),
        KORVATHI_LAB(LabBuilder.SIZE, LabBuilder.DEPTH + 1, 7, 24, 12, LabBuilder.HATCH_X, LabBuilder.HATCH_Z),
        // See MainSite
        AURELIAN_MAIN_LAB(MainLabBuilder.SIZE, MainLabBuilder.DEPTH + 1, 12, 48, 8, MainLabBuilder.DOOR_X, MainLabBuilder.DOOR_Z),
        KORVATHI_MAIN_LAB(MainLabBuilder.SIZE, MainLabBuilder.DEPTH + 1, 12, 48, 8, MainLabBuilder.DOOR_X, MainLabBuilder.DOOR_Z),
        CRANE_TOWER(CraneTowerBuilder.SIZE, 0, CraneTowerBuilder.HEIGHT, 10, 8, CraneTowerBuilder.DOOR_X, CraneTowerBuilder.DOOR_Z);

        final int size;
        final int depth;
        final int height;
        final int maxRise;
        final int maxDrop;
        final int doorX, doorZ; // only for those that can be tracked

        Kind(int size, int depth, int height, int maxRise, int maxDrop) {
            this(size, depth, height, maxRise, maxDrop, -1, -1);
        }

        Kind(int size, int depth, int height, int maxRise, int maxDrop, int doorX, int doorZ) {
            this.size = size;
            this.depth = depth;
            this.height = height;
            this.maxRise = maxRise;
            this.maxDrop = maxDrop;
            this.doorX = doorX;
            this.doorZ = doorZ;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        boolean isLab() {
            return this == AURELIAN_LAB || this == KORVATHI_LAB;
        }

        /** Those of the main_labs set. */
        boolean isMain() {
            return this == AURELIAN_MAIN_LAB || this == KORVATHI_MAIN_LAB || this == CRANE_TOWER;
        }

        boolean isTracked() {
            return isLab() || isMain();
        }
    }

    public static final Codec<LandmarkStructure> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            settingsCodec(instance),
            StringRepresentable.fromEnum(Kind::values).fieldOf("kind").forGetter(structure -> structure.kind)
    ).apply(instance, LandmarkStructure::new));

    private static final int SAMPLES = 5; // along each side
    private static final int VILLAGE_DISTANCE = 8; // in chunks

    private final Kind kind;

    public LandmarkStructure(StructureSettings settings, Kind kind) {
        super(settings);
        this.kind = kind;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (kind == Kind.SETTLEMENT) return SettlementSite.find(context);
        if (kind.isMain()) return MainSite.find(context, kind);
        if (MainSite.isNear(context, context.chunkPos().getMiddleBlockX(), context.chunkPos().getMiddleBlockZ(), kind.size)) return Optional.empty();
        if (isNearVillage(context, context.chunkPos())) return Optional.empty();
        if (GroundZero.isNear(context.randomState(), context.chunkPos().getMiddleBlockX(),
                context.chunkPos().getMiddleBlockZ(), kind.size)) return Optional.empty();

        if (kind != Kind.VAULT && !kind.isLab()) return findSite(context, Rotation.getRandom(context.random()));
        // Turn the entrance until it faces open ground
        for (Rotation rotation : Rotation.getShuffled(context.random())) {
            Optional<GenerationStub> site = findSite(context, rotation);
            if (site.isPresent()) return site;
        }
        return Optional.empty();
    }

    private Optional<GenerationStub> findSite(GenerationContext context, Rotation rotation) {
        long seed = context.random().nextLong();
        int minX = context.chunkPos().getMiddleBlockX() - kind.size / 2;
        int minZ = context.chunkPos().getMiddleBlockZ() - kind.size / 2;

        int[] heights = new int[SAMPLES * SAMPLES];
        for (int i = 0; i < SAMPLES; i++) {
            for (int j = 0; j < SAMPLES; j++) {
                int height = groundHeight(context, minX + i * (kind.size - 1) / (SAMPLES - 1), minZ + j * (kind.size - 1) / (SAMPLES - 1));
                if (height < 0) return Optional.empty();
                heights[i * SAMPLES + j] = height;
            }
        }
        Arrays.sort(heights);
        int ground = heights[heights.length / 2];
        if (kind == Kind.VAULT) {
            // The entrance has to be level with the ground right there, and with the way that leads to it
            ground = heightAt(context, rotation, minX, minZ, VaultBuilder.DOOR_X, VaultBuilder.DOOR_Z);
            if (ground < 0) return Optional.empty();
            for (int distance = 1; distance <= 9; distance += 2) {
                int height = heightAt(context, rotation, minX, minZ, VaultBuilder.DOOR_X, -distance);
                if (Math.abs(height - ground) > 1 + distance / 3) return Optional.empty();
            }
        }
        if (kind.isLab()) {
            ground = heightAt(context, rotation, minX, minZ, LabBuilder.HATCH_X, LabBuilder.HATCH_Z);
            if (ground < 0) return Optional.empty();
            for (int side = -3; side <= 3; side += 3) {
                // Level with the ground to the sides, and with the way that leads to it
                int beside = heightAt(context, rotation, minX, minZ, LabBuilder.HATCH_X + side, LabBuilder.HATCH_Z);
                int before = heightAt(context, rotation, minX, minZ, LabBuilder.HATCH_X, LabBuilder.HATCH_Z + side + 6);
                if (Math.abs(beside - ground) > 2 || Math.abs(before - ground) > 1 + (side + 6) / 4) return Optional.empty();
            }
        }
        if (heights[0] < ground - kind.maxDrop || heights[heights.length - 1] > ground + kind.maxRise) return Optional.empty();
        HighwayNetwork highways = HighwayNetwork.get(context.randomState());
        if (highways != null && highways.isNear(minX + kind.size / 2, minZ + kind.size / 2, kind.size * 3 / 4 + 8)) return Optional.empty();

        int y = ground;
        return Optional.of(new GenerationStub(new BlockPos(minX + kind.size / 2, y, minZ + kind.size / 2),
                builder -> builder.addPiece(new LandmarkPiece(kind, seed, rotation, minX, y, minZ))));
    }

    private int heightAt(GenerationContext context, Rotation rotation, int minX, int minZ, int x, int z) {
        BlockPos pos = LandmarkBuilder.rotate(x, z, kind.size, rotation);
        return groundHeight(context, minX + pos.getX(), minZ + pos.getZ());
    }

    // The placement rules can only keep away from one kind of structure, and that is the cities
    static boolean isNearVillage(GenerationContext context, ChunkPos chunk) {
        StructureSet villages = context.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).get(BuiltinStructureSets.VILLAGES);
        if (villages == null || !(villages.placement() instanceof RandomSpreadStructurePlacement placement)) return false;
        for (int dx = -VILLAGE_DISTANCE; dx <= VILLAGE_DISTANCE; dx += VILLAGE_DISTANCE) {
            for (int dz = -VILLAGE_DISTANCE; dz <= VILLAGE_DISTANCE; dz += VILLAGE_DISTANCE) {
                ChunkPos village = placement.getPotentialStructureChunk(context.seed(), chunk.x + dx, chunk.z + dz);
                if (village.getChessboardDistance(chunk) <= VILLAGE_DISTANCE) return true;
            }
        }
        return false;
    }

    // Height of the top ground block, or -1 if it is under water
    static int groundHeight(GenerationContext context, int x, int z) {
        int surface = context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG,
                context.heightAccessor(), context.randomState());
        if (surface >= context.chunkGenerator().getSeaLevel()) return surface; // measuring is slow, and this can't be the sea
        int floor = context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG,
                context.heightAccessor(), context.randomState());
        return floor < surface ? -1 : surface;
    }

    @Override
    public StructureType<?> type() {
        return WastelandWorldgen.LANDMARK.get();
    }
}
