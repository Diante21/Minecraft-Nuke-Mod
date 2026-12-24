package net.cozy.nukemod.wasteland.caves;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.wasteland.regions.RegionBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.ArrayList;
import java.util.List;

/** Somebody came down here for the crystals and didn't make it back. Left behind: a cold fire, waste barrels and a chest. */
public class ProspectorCampFeature extends Feature<NoneFeatureConfiguration> {

    private static final int REACH = 2;
    private static final int ROOM = 16; // flat spots needed out of 25
    private static final ResourceLocation LOOT = new ResourceLocation(NukeMod.MOD_ID, "chests/prospector_camp");

    ProspectorCampFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    // Starts in the air right above the floor
    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos middle = context.origin();
        BlockState ground = level.getBlockState(middle.below());
        if (!CrystalFeature.isRock(ground) && !ground.is(RegionBlocks.TOXIC_SLUDGE.get())) return false; // not on a giant mushroom

        List<BlockPos> spots = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-REACH, 0, -REACH), middle.offset(REACH, 0, REACH))) {
            if (isFree(level, pos)) spots.add(pos.immutable());
        }
        if (spots.size() < ROOM || !spots.remove(middle)) return false;

        set(level, middle, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
        BlockPos chest = take(spots, random);
        Direction facing = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        for (Direction side : Direction.Plane.HORIZONTAL) if (spots.contains(chest.relative(side)) || chest.relative(side).equals(middle)) facing = side;
        set(level, chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing));
        RandomizableContainerBlockEntity.setLootTable(level, random, chest, LOOT);

        for (int i = 2 + random.nextInt(3); i > 0; i--) {
            BlockPos pos = take(spots, random);
            Direction.Axis axis = Direction.Axis.values()[random.nextInt(3)];
            set(level, pos, RegionBlocks.WASTE_BARREL.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis));
            if (random.nextInt(3) == 0) set(level, pos.above(), RegionBlocks.WASTE_BARREL.get().defaultBlockState());
        }
        set(level, take(spots, random), Blocks.SKELETON_SKULL.defaultBlockState().setValue(SkullBlock.ROTATION, random.nextInt(16)));
        set(level, take(spots, random), Blocks.SOUL_LANTERN.defaultBlockState());
        set(level, take(spots, random), Blocks.BROWN_CARPET.defaultBlockState());
        set(level, take(spots, random), (random.nextBoolean() ? Blocks.CRAFTING_TABLE : Blocks.BARREL).defaultBlockState());
        return true;
    }

    private static boolean isFree(WorldGenLevel level, BlockPos pos) {
        return level.isEmptyBlock(pos) && level.isEmptyBlock(pos.above())
                && level.getBlockState(pos.below()).isCollisionShapeFullBlock(level, pos.below());
    }

    private static BlockPos take(List<BlockPos> spots, RandomSource random) {
        return spots.remove(random.nextInt(spots.size()));
    }

    private static void set(WorldGenLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, Block.UPDATE_CLIENTS);
    }
}
