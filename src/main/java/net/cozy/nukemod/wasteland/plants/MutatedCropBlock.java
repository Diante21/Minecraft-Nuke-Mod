package net.cozy.nukemod.wasteland.plants;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Supplier;

/** Needs no farmland or water, though it grows faster with them. Radiation speeds it up too. */
public class MutatedCropBlock extends CropBlock {

    private final Supplier<? extends ItemLike> seeds;

    public MutatedCropBlock(Properties properties, Supplier<? extends ItemLike> seeds) {
        super(properties);
        this.seeds = seeds;
    }

    @Override
    protected boolean mayPlaceOn(BlockState ground, BlockGetter level, BlockPos pos) {
        return ground.is(Blocks.FARMLAND) || ground.is(BlockTags.DIRT);
    }

    // Unlike other crops it lives on in the dark, but it only grows in light
    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return mayPlaceOn(level.getBlockState(pos.below()), level, pos.below());
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        super.randomTick(state, level, pos, random);
        BlockState now = level.getBlockState(pos);
        if (now.is(this) && !isMaxAge(now) && WastelandPlants.isIrradiated(level, pos)) super.randomTick(now, level, pos, random);
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return seeds.get();
    }
}
