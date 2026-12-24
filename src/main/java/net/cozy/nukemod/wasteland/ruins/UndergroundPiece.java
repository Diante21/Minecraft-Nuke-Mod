package net.cozy.nukemod.wasteland.ruins;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraftforge.common.world.PieceBeardifierModifier;

/**
 * Something under one stretch of street or one crossing. The street is 7 wide: x goes across it
 * from 0 to 6 and z along it, whichever way it runs in the world.
 */
abstract class UndergroundPiece extends StructurePiece implements PieceBeardifierModifier {

    final boolean alongX;
    final int x, ground, z; // the corner of the street above
    final long seed;

    UndergroundPiece(StructurePieceType type, BoundingBox box, boolean alongX, int x, int ground, int z, long seed) {
        super(type, 0, box);
        this.alongX = alongX;
        this.x = x;
        this.ground = ground;
        this.z = z;
        this.seed = seed;
    }

    UndergroundPiece(StructurePieceType type, CompoundTag tag) {
        super(type, tag);
        this.alongX = tag.getBoolean("AlongX");
        this.x = tag.getInt("X");
        this.ground = tag.getInt("Ground");
        this.z = tag.getInt("Z");
        this.seed = tag.getLong("Seed");
    }

    final Rotation rotation() {
        return alongX ? Rotation.COUNTERCLOCKWISE_90 : Rotation.NONE;
    }

    final BlockPos world(int localX, int localY, int localZ) {
        return world(alongX, x, ground, z, localX, localY, localZ);
    }

    static BlockPos world(boolean alongX, int x, int ground, int z, int localX, int localY, int localZ) {
        return alongX ? new BlockPos(x + localZ, ground + localY, z + RuinsStructure.ROAD - 1 - localX)
                : new BlockPos(x + localX, ground + localY, z + localZ);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putBoolean("AlongX", alongX);
        tag.putInt("X", x);
        tag.putInt("Ground", ground);
        tag.putInt("Z", z);
        tag.putLong("Seed", seed);
    }

    // The land is shaped to fit the streets. What is below must not change it, or it would hollow out the ground above.
    @Override
    public TerrainAdjustment getTerrainAdjustment() {
        return TerrainAdjustment.NONE;
    }

    @Override
    public BoundingBox getBeardifierBox() {
        return boundingBox;
    }

    @Override
    public int getGroundLevelDelta() {
        return 0;
    }
}
