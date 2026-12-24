package net.cozy.nukemod.wasteland.storm;

import net.cozy.nukemod.wasteland.regions.Region;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A thin layer left behind by rad storms. You can walk through it and build over it, and the wind slowly takes it away. */
@SuppressWarnings("deprecation")
public class AshBlock extends Block {

    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 2, 16);
    private static final int BLOW_AWAY_RARITY = 20; // 1 in N random ticks, so it lasts about a day

    public AshBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return Block.isFaceFull(level.getBlockState(pos.below()).getCollisionShape(level, pos.below()), Direction.UP);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level,
                                  BlockPos pos, BlockPos neighborPos) {
        return canSurvive(state, level, pos) ? state : Blocks.AIR.defaultBlockState();
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (Region.of(level.getBiome(pos)) == Region.BURNED_FOREST) return; // there is always more
        if (!RadStorm.isRaging(level) && random.nextInt(BLOW_AWAY_RARITY) == 0) level.removeBlock(pos, false);
    }
}
