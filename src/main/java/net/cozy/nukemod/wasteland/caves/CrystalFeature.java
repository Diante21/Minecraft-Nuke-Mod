package net.cozy.nukemod.wasteland.caves;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.phys.Vec3;

/** A group of giant crystals that lean away from each other, on the floor or on the ceiling. */
public class CrystalFeature extends Feature<NoneFeatureConfiguration> {

    // --- Tune these to taste ---
    private static final int SHORTEST = 4, LONGEST = 9;
    private static final float ON_CEILING = 0.35f;
    private static final int HIGHEST_CEILING = 16;

    CrystalFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    // Starts in the air right above the floor
    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos floor = context.origin();
        int height = 0;
        while (height < HIGHEST_CEILING && level.isEmptyBlock(floor.above(height))) height++;
        if (height < SHORTEST + 2) return false; // too low to walk past

        boolean ceiling = height < HIGHEST_CEILING && random.nextFloat() < ON_CEILING;
        BlockPos base = ceiling ? floor.above(height) : floor.below();
        if (!isRock(level.getBlockState(base))) return false;

        int longest = Math.min(LONGEST, height - 2);
        double turn = random.nextDouble() * Mth.TWO_PI;
        int crystals = Mth.nextInt(random, 3, 5);
        for (int i = 0; i < crystals; i++) {
            double angle = turn + i * Mth.TWO_PI / crystals, lean = i == 0 ? 0.2 : 0.5 + random.nextDouble() * 0.6;
            int length = i == 0 ? longest : Mth.nextInt(random, 2, Math.max(2, longest * 2 / 3));
            Vec3 direction = new Vec3(Math.cos(angle) * lean, ceiling ? -1 : 1, Math.sin(angle) * lean).normalize();
            crystal(level, Vec3.atCenterOf(base), direction, length, i == 0 && length > 6 ? 1.5 : 1);
        }
        return true;
    }

    private static void crystal(WorldGenLevel level, Vec3 base, Vec3 direction, int length, double thickness) {
        for (double along = -1; along <= length; along += 0.5) {
            Vec3 center = base.add(direction.scale(along));
            double radius = thickness * Math.min(1, (length - along) / length * 1.3); // comes to a point
            int reach = Mth.ceil(radius);
            BlockPos middle = BlockPos.containing(center);
            for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-reach, 0, -reach), middle.offset(reach, 0, reach))) {
                boolean core = pos.equals(middle);
                if (!core && Math.hypot(pos.getX() + 0.5 - center.x, pos.getZ() + 0.5 - center.z) > radius) continue;
                BlockState state = level.getBlockState(pos);
                if (state.isAir() || isRock(state) || state.is(IrradiatedCaves.CRYSTAL.get()) || state.is(IrradiatedCaves.GLOW_THREADS.get())) place(level, pos);
            }
        }
        tip(level, BlockPos.containing(base.add(direction.scale(length))), direction.y > 0 ? Direction.UP : Direction.DOWN);
    }

    // A sharp end, if there is room for one
    private static void tip(WorldGenLevel level, BlockPos end, Direction side) {
        if (level.getBlockState(end).is(IrradiatedCaves.CRYSTAL_BLOCK.get()) && level.isEmptyBlock(end.relative(side))) {
            level.setBlock(end.relative(side), IrradiatedCaves.CRYSTAL.get().defaultBlockState().setValue(RadCrystalBlock.FACING, side), Block.UPDATE_CLIENTS);
        }
    }

    // Threads that hang down onto the crystal end there
    private static void place(WorldGenLevel level, BlockPos pos) {
        level.setBlock(pos, IrradiatedCaves.CRYSTAL_BLOCK.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        BlockPos above = pos.above();
        BlockState thread = level.getBlockState(above);
        if (thread.is(IrradiatedCaves.GLOW_THREADS.get())) level.setBlock(above, thread.setValue(GlowThreadsBlock.TIP, true), Block.UPDATE_CLIENTS);
    }

    static boolean isRock(BlockState state) {
        return state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(IrradiatedCaves.STONE.get()) || state.is(IrradiatedCaves.DEEPSLATE.get());
    }
}
