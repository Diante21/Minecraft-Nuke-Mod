package net.cozy.nukemod.wasteland.ruins;

import net.cozy.nukemod.NukeMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;

import java.util.List;

/** What the vault and the landmarks above ground share. The ground layer is y = 0 and the front is at z = 0. */
abstract class LandmarkBuilder extends StructureCanvas {

    final LandmarkPiece piece;
    final int size;
    final RandomSource random; // gives the same numbers in every chunk
    private final int ground;

    LandmarkBuilder(LandmarkPiece piece, WorldGenLevel level, BoundingBox chunk) {
        super(level, chunk, piece.seed, piece.rotation);
        this.piece = piece;
        this.size = piece.kind.size;
        this.ground = piece.ground();
        this.random = RandomSource.create(piece.seed);
    }

    abstract void build();

    /** Turns a position in a square of the given size, keeping it inside the square. */
    static BlockPos rotate(int x, int z, int size, Rotation rotation) {
        int last = size - 1;
        return switch (rotation) {
            case NONE -> new BlockPos(x, 0, z);
            case CLOCKWISE_90 -> new BlockPos(last - z, 0, x);
            case CLOCKWISE_180 -> new BlockPos(last - x, 0, last - z);
            case COUNTERCLOCKWISE_90 -> new BlockPos(z, 0, last - x);
        };
    }

    @Override
    final BlockPos world(int x, int y, int z) {
        BlockPos turned = rotate(x, z, size, piece.rotation);
        return turned.offset(piece.getBoundingBox().minX(), ground + y, piece.getBoundingBox().minZ());
    }

    /** Fills holes under a block, down to solid ground. */
    final void support(int x, int y, int z, int deepest, Block block) {
        for (int i = y; i > y - deepest; i--) {
            BlockPos pos = world(x, i, z);
            if (!chunk.isInside(pos)) return;
            BlockState state = level.getBlockState(pos);
            if (state.getFluidState().isEmpty() && !state.canBeReplaced()) return;
            put(x, i, z, block);
        }
    }

    /** One of these, always the same for this landmark if the calls come in the same order. */
    final <T> T pick(T[] options) {
        return options[(int) (random.nextFloat() * options.length)];
    }

    /** A lectern with one of the records in loot_tables/lore on it. */
    final void openBook(int x, int y, int z, Direction facing, String record) {
        put(x, y, z, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, facing).setValue(LecternBlock.HAS_BOOK, true));
        BlockPos pos = world(x, y, z);
        if (!chunk.isInside(pos) || !(level.getBlockEntity(pos) instanceof LecternBlockEntity lectern)) return;
        List<ItemStack> book = level.getLevel().getServer().getLootData().getLootTable(new ResourceLocation(NukeMod.MOD_ID, "lore/" + record))
                .getRandomItems(new LootParams.Builder(level.getLevel()).create(LootContextParamSets.EMPTY), piece.seed);
        if (!book.isEmpty()) lectern.setBook(book.get(0));
    }
}
