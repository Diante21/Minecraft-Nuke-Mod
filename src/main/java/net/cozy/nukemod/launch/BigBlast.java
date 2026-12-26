package net.cozy.nukemod.launch;

import net.cozy.nukemod.Config;
import net.cozy.nukemod.block.UraniumBlocks;
import net.cozy.nukemod.materials.WastelandMaterials;
import net.cozy.nukemod.radiation.Radiation;
import net.cozy.nukemod.wasteland.regions.RegionBlocks;
import net.cozy.nukemod.wasteland.storm.RadStorm;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The explosion of a big missile. Whoever is near gets hurt at once. Then the crater opens and the
 * land around it burns, one ring of blocks each tick, so that the game never has to stop for it.
 */
final class BigBlast {

    // --- Tune these to taste ---
    private static final float BURNED = 2.2f;       // how far the land burns, as a multiple of the crater's radius
    private static final float HURTS = 3;           // how far it hurts
    private static final float IRRADIATES = 4;      // how far the radiation goes
    private static final float DAMAGE = 60;         // at the edge of the crater, out in the open
    private static final float RADS = 600;
    private static final float RADS_INDOORS = 0.2f; // what a roof lets through
    private static final float DEPTH = 0.45f;       // of the crater, as a multiple of its radius
    private static final float BLASTPROOF = 1200;   // obsidian and tougher blocks survive
    private static final int SEEN = 1500;           // blocks from which players see it

    // No drops, and no neighbors reacting to every single block
    private static final int QUIETLY = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    private final BlockPos center; // on the ground
    private final int radius;
    private int ring;

    private BigBlast(BlockPos center, int radius, int ring) {
        this.center = center;
        this.radius = radius;
        this.ring = ring;
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("Center", center.asLong());
        tag.putInt("Radius", radius);
        tag.putInt("Ring", ring);
        return tag;
    }

    static BigBlast load(CompoundTag tag) {
        return new BigBlast(BlockPos.of(tag.getLong("Center")), tag.getInt("Radius"), tag.getInt("Ring"));
    }

    static int reach(int radius) {
        return Mth.ceil(radius * BURNED);
    }

    static double dangerRadius(int radius) {
        return radius * IRRADIATES;
    }

    // ---------------------------------------------------------------- the flash

    static BigBlast detonate(ServerLevel level, int x, int z, int radius, @Nullable ServerPlayer owner) {
        BigBlast blast = new BigBlast(new BlockPos(x, ground(level, x, z, radius), z), radius, 0);
        blast.hurt(level, owner);
        for (ServerPlayer player : level.players()) {
            if (Math.hypot(player.getX() - x, player.getZ() - z) < SEEN) LaunchNetwork.showBlast(player, blast.center, radius);
        }
        RadStorm.fallout(level);
        return blast;
    }

    // The usual height around there, so that a tower or a tree in the middle doesn't matter
    private static int ground(ServerLevel level, int x, int z, int radius) {
        List<Integer> heights = new ArrayList<>();
        for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++) heights.add(top(level, x + i * radius / 2, z + j * radius / 2));
        Collections.sort(heights);
        return heights.get(heights.size() / 2);
    }

    // The highest block that isn't air
    private static int top(ServerLevel level, int x, int z) {
        level.getChunk(x >> 4, z >> 4);
        return level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
    }

    private void hurt(ServerLevel level, @Nullable ServerPlayer owner) {
        Vec3 fireball = Vec3.atCenterOf(center).add(0, radius * 0.4, 0);
        for (Entity entity : level.getEntitiesOfClass(Entity.class, new AABB(center).inflate(radius * IRRADIATES))) {
            double distance = Math.hypot(entity.getX() - fireball.x, entity.getZ() - fireball.z);
            boolean inside = distance < radius && entity.getY() >= floor(distance / radius) - 1;
            if (entity instanceof Display || entity instanceof ItemEntity) { // signs, and things lying around
                if (inside && Config.launchBreaksBlocks) entity.discard();
                continue;
            }
            if (!(entity instanceof LivingEntity living) || !living.isAlive()) continue;
            if (living instanceof ServerPlayer player && distance < radius * IRRADIATES) {
                boolean outside = inside || RadStorm.isOutside(level, BlockPos.containing(player.getEyePosition()));
                Radiation.exposeOutside(player, (float) (RADS * (1 - distance / (radius * IRRADIATES)) * (outside ? 1 : RADS_INDOORS)));
            }
            float damage = 0;
            if (inside) {
                damage = 1000;
            } else if (distance < radius * HURTS) { // walls and hills help
                double near = 1 - Math.max(0, distance - radius) / (radius * (HURTS - 1));
                damage = (float) (DAMAGE * near * near) * Explosion.getSeenPercent(fireball, living);
            }
            if (damage < 0.5f) continue;
            living.invulnerableTime = 0;
            living.hurt(level.damageSources().explosion(null, owner), damage);
            living.setSecondsOnFire(5);
        }
    }

    // ---------------------------------------------------------------- the crater

    /** Moves on by one ring. True once it's over. */
    boolean spread(ServerLevel level) {
        if (!Config.launchBreaksBlocks) return true;
        for (int dx = -ring; dx <= ring; dx++) {
            for (int dz = -ring; dz <= ring; dz++) {
                if ((int) Math.sqrt(dx * dx + dz * dz) != ring) continue;
                int x = center.getX() + dx, z = center.getZ() + dz;
                double wobble = Biome.BIOME_INFO_NOISE.getValue(x * 0.12, z * 0.12, false) * radius * 0.07;
                double t = Math.max(0, (Math.sqrt(dx * dx + dz * dz) + wobble) / radius);
                if (t < 1) dig(level, x, z, t);
                else burn(level, x, z, (t - 1) / (BURNED - 1));
            }
        }
        return ++ring > reach(radius);
    }

    // The bottom of the crater. t goes from 0 in the middle to 1 at the edge.
    private int floor(double t) {
        return center.getY() - (int) Math.round(radius * DEPTH * (1 - t * t));
    }

    private void dig(ServerLevel level, int x, int z, double t) {
        RandomSource random = level.random;
        int top = top(level, x, z);
        // Climbs up to the land around it near the edge
        double climb = Mth.clamp((t - 0.7) / 0.3, 0, 1);
        int land = Math.min(land(level, x, z, top), center.getY() + radius / 3); // higher than that, it is a stone wall or a cliff
        int floor = Math.max(level.getMinBuildHeight() + 1, Math.min(land, Mth.floor(Mth.lerp(climb * climb, floor(t), Math.max(land, floor(t))))));
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, top, z);
        boolean water = level.getFluidState(pos).is(FluidTags.WATER); // a lake fills it up again
        for (int y = top; y > floor; y--) {
            pos.setY(y);
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || survives(level, pos, state)) continue;
            set(level, pos, water ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState());
            if (water) level.scheduleTick(pos.immutable(), Fluids.WATER, 5 + random.nextInt(20));
        }
        pos.setY(floor);
        if (!survives(level, pos, level.getBlockState(pos))) set(level, pos, bottom(random, t));
        for (int y = floor - 1; y >= floor - 2; y--) { // no holes into caves, and nothing drips in
            BlockState below = level.getBlockState(pos.setY(y));
            if (below.isAir() || !below.getFluidState().isEmpty()) set(level, pos, Blocks.BLACKSTONE.defaultBlockState());
        }
        if (!water && t > 0.3 && random.nextFloat() < 0.02f) fire(level, pos.setY(floor + 1));
    }

    // Where the natural ground is, below whatever was built on it
    private int land(ServerLevel level, int x, int z, int top) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = top; y > center.getY() - 12; y--) if (isLand(level.getBlockState(pos.set(x, y, z)))) return y;
        return Math.min(top, center.getY());
    }

    private static boolean isLand(BlockState state) {
        return state.is(BlockTags.DIRT) || state.is(BlockTags.SAND) || state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.TERRACOTTA);
    }

    private static BlockState bottom(RandomSource random, double t) {
        float roll = random.nextFloat();
        if (t < 0.4 && roll < 0.02f) return UraniumBlocks.RADIOACTIVE_URANIUM_ORE.get().defaultBlockState();
        if (roll < 0.7 * (1 - t / 0.85)) return WastelandMaterials.TRINITITE.get().defaultBlockState();
        roll = random.nextFloat();
        return (roll < 0.35f ? Blocks.BLACKSTONE : roll < 0.6f ? Blocks.BASALT : roll < 0.66f ? Blocks.MAGMA_BLOCK
                : RegionBlocks.CHARRED_SOIL.get()).defaultBlockState();
    }

    // ---------------------------------------------------------------- the burned land around it

    // t goes from 0 at the crater to 1 where the damage ends. Works down from the top to the soil.
    private void burn(ServerLevel level, int x, int z, double t) {
        RandomSource random = level.random;
        double strength = 1 - Mth.clamp(t, 0, 1);
        int top = top(level, x, z);
        // The shock wave shears off whatever sticks out, less and less with the distance
        double noise = Biome.BIOME_INFO_NOISE.getValue(x * 0.2, z * 0.2, false);
        double stands = center.getY() + 3 + t * radius * 1.6 + noise * 5;
        int land = land(level, x, z, top);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = top; y > Math.max(top - 100, level.getMinBuildHeight()); y--) {
            pos.set(x, y, z);
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) continue;
            if (state.liquid()) return;
            boolean ground = y <= land && isLand(state);
            if (!survives(level, pos, state)) {
                boolean gone = y > land && (y > stands + random.nextInt(2)
                        // Holes in the walls, a few blocks wide
                        || Biome.BIOME_INFO_NOISE.getValue(x * 0.21 + y * 0.13, z * 0.21 - y * 0.17, false) > 0.25 + t * 0.7 && !state.hasBlockEntity());
                BlockState burned = gone ? Blocks.AIR.defaultBlockState() : burned(random, state, strength, ground);
                if (burned != null) set(level, pos, burned);
            }
            if (ground) {
                if (y == top) {
                    if (t < 0.12 && random.nextFloat() < 0.5f) set(level, pos.setY(y + 1), (random.nextBoolean() ? Blocks.BLACKSTONE : RegionBlocks.CHARRED_SOIL.get()).defaultBlockState());
                    else if (random.nextFloat() < 0.05 * strength) fire(level, pos.setY(y + 1));
                }
                return;
            }
        }
    }

    // What becomes of a block, or null if it stays
    @Nullable
    private static BlockState burned(RandomSource random, BlockState state, double strength, boolean ground) {
        BlockState air = Blocks.AIR.defaultBlockState();
        float roll = random.nextFloat();
        if (state.is(BlockTags.LEAVES) || state.is(BlockTags.ICE) || state.is(Blocks.SNOW) || state.is(Tags.Blocks.GLASS) || state.is(Tags.Blocks.GLASS_PANES)
                || state.is(BlockTags.WOOL) || state.is(BlockTags.WOOL_CARPETS) || state.is(BlockTags.REPLACEABLE)) return roll < 0.3 + strength ? air : null;
        if (ground) {
            if (roll > strength * 1.3) return null;
            if (state.is(BlockTags.SAND)) return RegionBlocks.GLASSED_SAND.get().defaultBlockState();
            return state.is(BlockTags.DIRT) ? RegionBlocks.CHARRED_SOIL.get().defaultBlockState() : null;
        }
        if (state.is(BlockTags.LOGS)) {
            if (roll < strength * 0.4) return air;
            BlockState log = (random.nextFloat() < 0.15f ? RegionBlocks.SMOLDERING_LOG : RegionBlocks.CHARRED_LOG).get().defaultBlockState();
            return state.hasProperty(RotatedPillarBlock.AXIS) && log.hasProperty(RotatedPillarBlock.AXIS)
                    ? log.setValue(RotatedPillarBlock.AXIS, state.getValue(RotatedPillarBlock.AXIS)) : log;
        }
        if (state.getBlock() instanceof FenceBlock && state.is(BlockTags.WOODEN_FENCES)) {
            return roll < strength * 0.6 ? air : RegionBlocks.CHARRED_FENCE.get().withPropertiesOf(state);
        }
        if (state.hasBlockEntity()) return null; // chests make it
        if (state.is(BlockTags.PLANKS) || state.is(BlockTags.WOODEN_STAIRS) || state.is(BlockTags.WOODEN_SLABS)) return roll < strength * 0.7 ? air : null;
        return null;
    }

    private static boolean survives(ServerLevel level, BlockPos pos, BlockState state) {
        return state.getExplosionResistance(level, pos, null) >= BLASTPROOF;
    }

    private static void fire(ServerLevel level, BlockPos pos) {
        if (level.getBlockState(pos).isAir() && BaseFireBlock.canBePlacedAt(level, pos, net.minecraft.core.Direction.UP)) {
            level.setBlock(pos, BaseFireBlock.getState(level, pos), Block.UPDATE_ALL);
        }
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state) {
        if (level.getBlockState(pos).hasBlockEntity()) level.removeBlockEntity(pos); // or a chest would throw out everything in it
        level.setBlock(pos, state, QUIETLY);
    }
}
