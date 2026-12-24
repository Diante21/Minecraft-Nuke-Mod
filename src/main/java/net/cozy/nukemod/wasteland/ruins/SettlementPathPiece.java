package net.cozy.nukemod.wasteland.ruins;

import net.cozy.nukemod.wasteland.WastelandWorldgen;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraftforge.common.world.PieceBeardifierModifier;

/** The dirt track from a highway to the gate of a settlement, with a sign where they meet. */
public class SettlementPathPiece extends StructurePiece implements PieceBeardifierModifier {

    private static final double HALF_WIDTH = 1.7;
    private static final int MARGIN = 6;
    private static final int SIGN_COLOR = 0xFF5A3A1E;

    private final long seed;
    private final BlockPos gate;
    private final BlockPos end;
    private final double roadX, roadZ; // which way the road goes

    SettlementPathPiece(long seed, BlockPos gate, BlockPos end, double roadX, double roadZ) {
        super(WastelandWorldgen.SETTLEMENT_PATH_PIECE.get(), 0, BoundingBox.fromCorners(gate, end).inflatedBy(MARGIN));
        this.seed = seed;
        this.gate = gate;
        this.end = end;
        this.roadX = roadX;
        this.roadZ = roadZ;
    }

    public SettlementPathPiece(CompoundTag tag) {
        super(WastelandWorldgen.SETTLEMENT_PATH_PIECE.get(), tag);
        this.seed = tag.getLong("Seed");
        this.gate = NbtUtils.readBlockPos(tag.getCompound("Gate"));
        this.end = NbtUtils.readBlockPos(tag.getCompound("End"));
        this.roadX = tag.getDouble("RoadX");
        this.roadZ = tag.getDouble("RoadZ");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putLong("Seed", seed);
        tag.put("Gate", NbtUtils.writeBlockPos(gate));
        tag.put("End", NbtUtils.writeBlockPos(end));
        tag.putDouble("RoadX", roadX);
        tag.putDouble("RoadZ", roadZ);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                            RandomSource random, BoundingBox chunkBox, ChunkPos chunk, BlockPos pivot) {
        new Builder(level, chunkBox).path();
    }

    /** Comes last, as building the road would clear it away. */
    void buildSign(WorldGenLevel level, BoundingBox chunk) {
        new Builder(level, chunk).sign();
    }

    // It follows the land by itself
    @Override
    public BoundingBox getBeardifierBox() {
        return boundingBox;
    }

    @Override
    public TerrainAdjustment getTerrainAdjustment() {
        return TerrainAdjustment.NONE;
    }

    @Override
    public int getGroundLevelDelta() {
        return 0;
    }

    private class Builder extends StructureCanvas {
        Builder(WorldGenLevel level, BoundingBox chunk) {
            super(level, chunk, seed, Rotation.NONE);
        }

        @Override
        BlockPos world(int x, int y, int z) {
            return new BlockPos(x, y, z);
        }

        void path() {
            double dx = end.getX() - gate.getX(), dz = end.getZ() - gate.getZ();
            double length = Math.max(1, Math.hypot(dx, dz));
            for (int x = Math.max(boundingBox.minX(), chunk.minX()); x <= Math.min(boundingBox.maxX(), chunk.maxX()); x++) {
                for (int z = Math.max(boundingBox.minZ(), chunk.minZ()); z <= Math.min(boundingBox.maxZ(), chunk.maxZ()); z++) {
                    if ((Math.hypot(x - signX(), z - signZ()) < 5 || Math.hypot(x - gate.getX(), z - gate.getZ()) < 6) && hash(x, 3, z) < 0.85f) clearing(x, z);
                    double t = ((x - gate.getX()) * dx + (z - gate.getZ()) * dz) / (length * length);
                    if (t < 0 || t > 1.1) continue;
                    double away = Math.abs((x - gate.getX()) * dz - (z - gate.getZ()) * dx) / length;
                    int height = Math.round((float) Mth.lerp(Math.min(1, t), gate.getY(), end.getY()));
                    int highest = height + (int) Math.max(0, (away - HALF_WIDTH) * 1.2);
                    if (away > HALF_WIDTH + 4) continue;

                    int top = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
                    for (int y = Math.max(top, highest + 3); y > highest; y--) put(x, y, z, Blocks.AIR.defaultBlockState());
                    if (away > HALF_WIDTH) {
                        if (away < HALF_WIDTH + 1.5) clearing(x, z);
                        continue;
                    }
                    Block surface = hash(x, 1, z) < 0.6f ? Blocks.PACKED_MUD : hash(x, 2, z) < 0.6f ? Blocks.GRAVEL : Blocks.COBBLESTONE;
                    put(x, height, z, surface.defaultBlockState());
                    for (int y = height - 1; y > height - 12; y--) {
                        BlockState state = level.getBlockState(new BlockPos(x, y, z));
                        if (!state.canBeReplaced() && state.getFluidState().isEmpty()) break;
                        put(x, y, z, Blocks.DIRT.defaultBlockState());
                    }
                }
            }
        }

        // Dead trees don't grow on this, so they can't hide the sign
        private void clearing(int x, int z) {
            int top = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1;
            if (level.getFluidState(new BlockPos(x, top + 1, z)).isEmpty()) put(x, top, z, hash(x, 4, z) < 0.5f ? Blocks.PACKED_MUD.defaultBlockState() : Blocks.GRAVEL.defaultBlockState());
        }

        // Past the shoulder and just beside the track
        private int signX() {
            double dx = gate.getX() - end.getX(), dz = gate.getZ() - end.getZ();
            return Mth.floor(end.getX() + (dx * 5 - dz * 3.5) / Math.max(1, Math.hypot(dx, dz)) + 0.5);
        }

        private int signZ() {
            double dx = gate.getX() - end.getX(), dz = gate.getZ() - end.getZ();
            return Mth.floor(end.getZ() + (dz * 5 + dx * 3.5) / Math.max(1, Math.hypot(dx, dz)) + 0.5);
        }

        // Readable from both directions of the road
        void sign() {
            double dx = gate.getX() - end.getX(), dz = gate.getZ() - end.getZ();
            int x = signX(), z = signZ();
            int top = end.getY() + 5;
            for (int y = top; y > end.getY() - 10; y--) {
                BlockPos pos = new BlockPos(x, y, z);
                if (!chunk.isInside(pos)) return;
                BlockState state = level.getBlockState(pos);
                if (y <= end.getY() && !state.canBeReplaced()) break;
                put(x, y, z, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState());
            }
            put(x, top + 1, z, Blocks.LANTERN.defaultBlockState());
            for (int side : new int[]{1, -1}) {
                // Someone driving the other way is looking at this side
                double facingX = roadX * side, facingZ = roadZ * side;
                boolean toTheRight = facingZ * dx - facingX * dz > 0;
                Component name = Component.literal(SettlementBuilder.name(seed)).withStyle(ChatFormatting.BOLD);
                Component text = Component.literal(toTheRight ? "" : "\u2190 ").append(name).append(toTheRight ? " \u2192" : "").append("\nTrading Post");
                bigText(new BlockPos(x, top, z), x + 0.5 + facingX * 0.75, top - 1.2, z + 0.5 + facingZ * 0.75,
                        (float) Math.toDegrees(Math.atan2(-facingX, facingZ)), text, 2.6f, SIGN_COLOR);
            }
        }
    }
}
