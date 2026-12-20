package net.cozy.nukemod.wasteland.ruins;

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

/** One lot or one stretch of road. The bottom of its bounding box is the ground layer. */
public class RuinPiece extends StructurePiece {

    public enum Kind {
        OFFICE(5), APARTMENTS(4), SHOP(5), HOUSE(4), GAS_STATION(8), PARKING(4), PARK(6), RUBBLE(8), CRATER(3),
        ROAD_X(6), ROAD_Z(6), CROSSING(6);

        final int floorHeight;

        Kind(int floorHeight) {
            this.floorHeight = floorHeight;
        }
    }

    final Kind kind;
    final int floors;
    final long seed;
    final Rotation facing;

    private RuinPiece(Kind kind, int floors, long seed, Rotation facing, BoundingBox box) {
        super(WastelandWorldgen.RUIN_PIECE.get(), 0, box);
        this.kind = kind;
        this.floors = floors;
        this.seed = seed;
        this.facing = facing;
    }

    public RuinPiece(CompoundTag tag) {
        super(WastelandWorldgen.RUIN_PIECE.get(), tag);
        this.kind = Kind.valueOf(tag.getString("Kind"));
        this.floors = tag.getInt("Floors");
        this.seed = tag.getLong("Seed");
        this.facing = Rotation.values()[tag.getInt("Facing")];
    }

    static RuinPiece lot(Kind kind, int floors, int x, int y, int z, RandomSource random) {
        int top = y + floors * kind.floorHeight + 9; // room for roofs
        return new RuinPiece(kind, floors, random.nextLong(), Rotation.getRandom(random),
                new BoundingBox(x, y, z, x + RuinsStructure.LOT - 1, top, z + RuinsStructure.LOT - 1));
    }

    static RuinPiece road(Kind kind, int x, int y, int z, RandomSource random) {
        int sizeX = kind == Kind.ROAD_X ? RuinsStructure.LOT : RuinsStructure.ROAD;
        int sizeZ = kind == Kind.ROAD_Z ? RuinsStructure.LOT : RuinsStructure.ROAD;
        return new RuinPiece(kind, 1, random.nextLong(), Rotation.NONE,
                new BoundingBox(x, y, z, x + sizeX - 1, y + kind.floorHeight, z + sizeZ - 1));
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString("Kind", kind.name());
        tag.putInt("Floors", floors);
        tag.putLong("Seed", seed);
        tag.putInt("Facing", facing.ordinal());
    }

    // Called once for every chunk the piece touches, so all randomness must come from the seed
    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                            RandomSource random, BoundingBox chunkBox, ChunkPos chunk, BlockPos pivot) {
        new RuinBuilder(this, level, chunkBox).build();
    }
}
