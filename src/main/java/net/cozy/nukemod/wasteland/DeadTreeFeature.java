package net.cozy.nukemod.wasteland;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** A bare tree with thin twigs and no leaves. Some are just a stump, or have fallen over. */
public class DeadTreeFeature extends Feature<DeadTreeFeature.Config> {

    /**
     * @param log    the wood to use, for example minecraft:oak_log. The matching bark block
     *               (oak_wood) and fence (oak_fence) are used for the branches and twigs.
     * @param source name of the tree feature this replaces. It keeps every replacement distinct,
     *               which Minecraft needs to put the features of all biomes in one order.
     */
    public record Config(Block log, String source) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BuiltInRegistries.BLOCK.byNameCodec().fieldOf("log").forGetter(Config::log),
                Codec.STRING.fieldOf("source").forGetter(Config::source)
        ).apply(instance, Config::new));

        Block bark() {
            return variant("_wood");
        }

        Block twig() {
            // Acacia has grey bark but bright orange fences, which don't look dead
            return log == Blocks.ACACIA_LOG ? Blocks.DARK_OAK_FENCE : variant("_fence");
        }

        private Block variant(String suffix) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(log);
            return BuiltInRegistries.BLOCK.getOptional(id.withPath(id.getPath().replace("_log", suffix))).orElse(log);
        }
    }

    private static final float MISSING_CHANCE = 0.45f; // thins out forests
    private static final float STUMP_CHANCE = 0.12f;
    private static final float FALLEN_CHANCE = 0.08f;
    private static final float GIANT_CHANCE = 0.10f;

    public DeadTreeFeature() {
        super(Config.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos base = context.origin();
        Block log = context.config().log();

        if (random.nextFloat() < MISSING_CHANCE) return false;

        if (!level.getBlockState(base.below()).is(BlockTags.DIRT)) return false;
        for (int y = 0; y < 4; y++) {
            if (!canReplace(level, base.above(y))) return false;
        }

        float roll = random.nextFloat();
        if (roll < STUMP_CHANCE) {
            placeTrunk(level, base, log, 1 + random.nextInt(2));
        } else if (roll < STUMP_CHANCE + FALLEN_CHANCE) {
            placeFallen(level, base, log, random);
        } else {
            placeStanding(level, base, context.config(), random, random.nextFloat() < GIANT_CHANCE);
        }
        return true;
    }

    private void placeTrunk(WorldGenLevel level, BlockPos base, Block log, int height) {
        for (int y = 0; y < height; y++) {
            placeLog(level, base.above(y), log, Direction.Axis.Y);
        }
    }

    private void placeFallen(WorldGenLevel level, BlockPos base, Block log, RandomSource random) {
        placeTrunk(level, base, log, 1);
        Direction direction = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        int length = 3 + random.nextInt(4);
        for (int i = 2; i < 2 + length; i++) {
            BlockPos pos = base.relative(direction, i);
            // Stop at ledges and slopes, so logs never float
            if (!canReplace(level, pos) || !level.getBlockState(pos.below()).isSolid()) return;
            placeLog(level, pos, log, direction.getAxis());
        }
    }

    private void placeStanding(WorldGenLevel level, BlockPos base, Config config, RandomSource random, boolean giant) {
        Block bark = config.bark();
        List<BlockPos> twigs = new ArrayList<>();

        int height = giant ? 9 + random.nextInt(5) : 4 + random.nextInt(4);
        placeTrunk(level, base, bark, height);
        // The trunk ends in a thin, broken tip
        for (int i = 0; i < 1 + random.nextInt(2); i++) {
            placeTwig(level, base.above(height + i), config.twig(), twigs);
        }

        int branches = giant ? 5 + random.nextInt(3) : 2 + random.nextInt(3);
        float angle = random.nextFloat() * Mth.TWO_PI;
        for (int i = 0; i < branches; i++) {
            // Spread the branches around the trunk and along its upper half
            angle += Mth.TWO_PI / branches + (random.nextFloat() - 0.5f);
            int start = Math.max(2, Mth.floor(height * (0.45f + 0.5f * i / branches)));
            int thick = giant ? 1 + random.nextInt(2) : random.nextInt(2);
            int length = thick + 2 + random.nextInt(3);
            placeBranch(level, base.above(start), config, angle, 0.3f + random.nextFloat() * 0.6f, thick, length, twigs);
        }

        // Fences only look connected once their neighbors are known
        for (BlockPos pos : twigs) {
            BlockState connected = Block.updateFromNeighbourShapes(level.getBlockState(pos), level, pos);
            setBlock(level, pos, connected);
        }
    }

    // Walks outwards and upwards one block at a time, so every piece touches the previous one
    private void placeBranch(WorldGenLevel level, BlockPos start, Config config, float angle, float rise,
                             int thick, int length, List<BlockPos> twigs) {
        Vec3 direction = new Vec3(Mth.cos(angle), rise, Mth.sin(angle));
        // Leave the trunk sideways first
        BlockPos pos = start.relative(Direction.getNearest(direction.x, 0, direction.z));

        for (int i = 0; i < length; i++) {
            if (i < thick) {
                placeLog(level, pos, config.bark(), Direction.getNearest(direction.x, 0, direction.z).getAxis());
            } else if (!placeTwig(level, pos, config.twig(), twigs)) {
                return;
            }
            // Take the step that stays closest to the line
            Vec3 goal = direction.scale((i + 2) / direction.length());
            Vec3 offset = goal.subtract(pos.getX() - start.getX(), pos.getY() - start.getY(), pos.getZ() - start.getZ());
            pos = pos.relative(Direction.getNearest(offset.x, Math.max(offset.y, 0), offset.z));
        }
    }

    private boolean placeTwig(WorldGenLevel level, BlockPos pos, Block twig, List<BlockPos> twigs) {
        if (!level.getBlockState(pos).isAir()) return false;
        setBlock(level, pos, twig.defaultBlockState());
        twigs.add(pos);
        return true;
    }

    private void placeLog(WorldGenLevel level, BlockPos pos, Block log, Direction.Axis axis) {
        if (!canReplace(level, pos)) return;
        BlockState state = log.defaultBlockState();
        if (state.hasProperty(RotatedPillarBlock.AXIS)) {
            state = state.setValue(RotatedPillarBlock.AXIS, axis);
        }
        setBlock(level, pos, state);
    }

    private static boolean canReplace(WorldGenLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.isAir() || state.is(BlockTags.LEAVES) || state.is(Blocks.WATER) || state.canBeReplaced();
    }
}
