package net.cozy.nukemod.wasteland.ruins;

import net.cozy.nukemod.labs.Nation;
import net.cozy.nukemod.wasteland.WastelandWorldgen;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** One whole landmark. */
public class LandmarkPiece extends StructurePiece {

    final LandmarkStructure.Kind kind;
    final long seed;
    final Rotation rotation;

    LandmarkPiece(LandmarkStructure.Kind kind, long seed, Rotation rotation, int x, int ground, int z) {
        super(WastelandWorldgen.LANDMARK_PIECE.get(), 0, new BoundingBox(x, ground - kind.depth, z,
                x + kind.size - 1, ground + kind.height, z + kind.size - 1));
        this.kind = kind;
        this.seed = seed;
        this.rotation = rotation;
    }

    public LandmarkPiece(CompoundTag tag) {
        super(WastelandWorldgen.LANDMARK_PIECE.get(), tag);
        this.kind = LandmarkStructure.Kind.valueOf(tag.getString("Kind"));
        this.seed = tag.getLong("Seed");
        this.rotation = Rotation.values()[tag.getInt("Facing")];
    }

    /** Height of the ground layer. */
    int ground() {
        return boundingBox.minY() + kind.depth;
    }

    /** Where a tracker leads to: the hatch of a small lab, and the front door of the others. */
    BlockPos entrance() {
        return LandmarkBuilder.rotate(kind.doorX, kind.doorZ, kind.size, rotation).offset(boundingBox.minX(), ground(), boundingBox.minZ());
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString("Kind", kind.name());
        tag.putLong("Seed", seed);
        tag.putInt("Facing", rotation.ordinal());
    }

    // Called once for every chunk the piece touches, so all randomness must come from the seed
    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                            RandomSource random, BoundingBox chunkBox, ChunkPos chunk, BlockPos pivot) {
        LandmarkBuilder builder = switch (kind) {
            case VAULT -> new VaultBuilder(this, level, chunkBox);
            case SETTLEMENT -> new SettlementBuilder(this, level, chunkBox);
            case MILITARY_BASE -> new MilitaryBaseBuilder(this, level, chunkBox);
            case POWER_PLANT -> new PowerPlantBuilder(this, level, chunkBox);
            case TRAIN_WRECK -> new TrainWreckBuilder(this, level, chunkBox);
            case AURELIAN_LAB -> new LabBuilder(this, level, chunkBox, Nation.AURELIA);
            case KORVATHI_LAB -> new LabBuilder(this, level, chunkBox, Nation.KORVATH);
            case AURELIAN_MAIN_LAB -> new MainLabBuilder(this, level, chunkBox, Nation.AURELIA);
            case KORVATHI_MAIN_LAB -> new MainLabBuilder(this, level, chunkBox, Nation.KORVATH);
            case CRANE_TOWER -> new CraneTowerBuilder(this, level, chunkBox);
            case MOTEL -> new MotelBuilder(this, level, chunkBox);
            default -> new SurfaceLandmarkBuilder(this, level, chunkBox);
        };
        builder.build();
    }
}
