package net.cozy.nukemod.wasteland.ruins;

import net.cozy.nukemod.wasteland.WastelandWorldgen;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** A stretch of sewer, between the street and the metro. A cistern lies beside the stretch with the same position. */
public class SewerPiece extends UndergroundPiece {

    enum Kind {
        TUNNEL(-1, 0, 13, 21), CROSSING(-1, -1, 7, 7), CISTERN(7, 0, 28, 21);

        final int minX, minZ, maxX, maxZ;

        Kind(int minX, int minZ, int maxX, int maxZ) {
            this.minX = minX;
            this.minZ = minZ;
            this.maxX = maxX;
            this.maxZ = maxZ;
        }
    }

    /** What a side room is used for. */
    enum Room {NONE, PUMPS, SMUGGLERS, HERMIT, NEST, MUTANTS}

    /** Flags in the detail of a tunnel. The room comes after them. */
    static final int MANHOLE = 1, METRO_LADDER = 2, CISTERN_DOOR = 4, ROOM = 8;

    final Kind kind;
    /** Of a tunnel: the flags. Of a crossing: its open sides, and 4 bits further those that end at a metro station. */
    final int detail;

    SewerPiece(Kind kind, boolean alongX, int x, int ground, int z, long seed, int detail) {
        super(WastelandWorldgen.SEWER_PIECE.get(), box(kind, alongX, x, ground, z, detail), alongX, x, ground, z, seed);
        this.kind = kind;
        this.detail = detail;
    }

    public SewerPiece(CompoundTag tag) {
        super(WastelandWorldgen.SEWER_PIECE.get(), tag);
        this.kind = Kind.valueOf(tag.getString("Kind"));
        this.detail = tag.getInt("Detail");
    }

    boolean has(int flag) {
        return (detail & flag) != 0;
    }

    Room room() {
        return kind == Kind.TUNNEL ? Room.values()[detail / ROOM] : Room.NONE;
    }

    private static BoundingBox box(Kind kind, boolean alongX, int x, int ground, int z, int detail) {
        boolean tunnel = kind == Kind.TUNNEL;
        int bottom = tunnel && (detail & METRO_LADDER) != 0 ? SewerBuilder.METRO_FLOOR : -12;
        int top = tunnel && (detail & MANHOLE) != 0 ? 3 : -3;
        int maxX = tunnel && detail < ROOM ? 7 : kind.maxX;
        return BoundingBox.fromCorners(world(alongX, x, ground, z, kind.minX, bottom, kind.minZ),
                world(alongX, x, ground, z, maxX, top, kind.maxZ));
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        super.addAdditionalSaveData(context, tag);
        tag.putString("Kind", kind.name());
        tag.putInt("Detail", detail);
    }

    // Called once for every chunk the piece touches, so all randomness must come from the seed
    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                            RandomSource random, BoundingBox chunkBox, ChunkPos chunk, BlockPos pivot) {
        new SewerBuilder(this, level, chunkBox).build();
    }
}
