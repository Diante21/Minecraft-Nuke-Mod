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

/** A stretch of metro. */
public class MetroPiece extends UndergroundPiece {

    enum Kind {
        STATION(-8, 0, 14, 21, 7), TUNNEL(-2, 0, 14, 21, -12), CROSSING(-1, -1, 7, 7, -12);

        final int minX, minZ, maxX, maxZ, top;

        Kind(int minX, int minZ, int maxX, int maxZ, int top) {
            this.minX = minX;
            this.minZ = minZ;
            this.maxX = maxX;
            this.maxZ = maxZ;
            this.top = top;
        }
    }

    /** Who lives in a station. */
    enum Style {GHOULS, RAIDERS, FLOODED, ROACHES}

    static final int DEEPEST = -21;

    final Kind kind;
    final int line;         // 0 or 1
    final int detail;       // a station's name and style, or the open sides of a crossing

    MetroPiece(Kind kind, boolean alongX, int x, int ground, int z, long seed, int line, int detail) {
        super(WastelandWorldgen.METRO_PIECE.get(), box(kind, alongX, x, ground, z), alongX, x, ground, z, seed);
        this.kind = kind;
        this.line = line;
        this.detail = detail;
    }

    public MetroPiece(CompoundTag tag) {
        super(WastelandWorldgen.METRO_PIECE.get(), tag);
        this.kind = Kind.valueOf(tag.getString("Kind"));
        this.line = tag.getInt("Line");
        this.detail = tag.getInt("Detail");
    }

    static int stationDetail(Style style, int name) {
        return style.ordinal() + name * Style.values().length;
    }

    Style style() {
        return Style.values()[detail % Style.values().length];
    }

    int name() {
        return detail / Style.values().length;
    }

    private static BoundingBox box(Kind kind, boolean alongX, int x, int ground, int z) {
        return BoundingBox.fromCorners(world(alongX, x, ground, z, kind.minX, DEEPEST, kind.minZ),
                world(alongX, x, ground, z, kind.maxX, kind.top, kind.maxZ));
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        super.addAdditionalSaveData(context, tag);
        tag.putString("Kind", kind.name());
        tag.putInt("Line", line);
        tag.putInt("Detail", detail);
    }

    // Called once for every chunk the piece touches, so all randomness must come from the seed
    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                            RandomSource random, BoundingBox chunkBox, ChunkPos chunk, BlockPos pivot) {
        new MetroBuilder(this, level, chunkBox).build();
    }
}
