package net.cozy.nukemod.wasteland.ruins;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.creatures.CreatureTypes;
import net.cozy.nukemod.creatures.Packs;
import net.cozy.nukemod.materials.WastelandMaterials;
import net.cozy.nukemod.nn.zombies.SmartZombieEntity;
import net.cozy.nukemod.nn.zombies.SmartZombieSpawning;
import net.cozy.nukemod.powerarmor.PowerArmorItems;
import net.cozy.nukemod.powerarmor.PowerArmorSuit;
import net.cozy.nukemod.settlers.Survivor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.function.Consumer;

/**
 * Tools for drawing part of a structure, one chunk at a time. Everything outside the chunk is
 * skipped, so all randomness has to come from the seed. Positions are local to the structure.
 */
abstract class StructureCanvas {

    static final BlockState AIR = Blocks.AIR.defaultBlockState();

    static final Block[] CAR_COLORS = {Blocks.RED_TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.CYAN_TERRACOTTA,
            Blocks.BROWN_TERRACOTTA, Blocks.LIGHT_GRAY_CONCRETE, Blocks.WEATHERED_CUT_COPPER, Blocks.BLUE_TERRACOTTA};

    final WorldGenLevel level;
    final BoundingBox chunk;
    private final long seed;
    private final Rotation rotation;

    StructureCanvas(WorldGenLevel level, BoundingBox chunk, long seed, Rotation rotation) {
        this.level = level;
        this.chunk = chunk;
        this.seed = seed;
        this.rotation = rotation;
    }

    /** Where a local position is in the world. */
    abstract BlockPos world(int x, int y, int z);

    // Clear the terrain above street level and fill holes below it
    final void prepareGround(BoundingBox box) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = Math.max(box.minX(), chunk.minX()); x <= Math.min(box.maxX(), chunk.maxX()); x++) {
            for (int z = Math.max(box.minZ(), chunk.minZ()); z <= Math.min(box.maxZ(), chunk.maxZ()); z++) {
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                for (int y = box.minY() + 1; y <= top; y++) {
                    level.setBlock(pos.set(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                Block surface = smooth(x, 0, z, 7) > 0.5f ? Blocks.COARSE_DIRT : Blocks.DIRT;
                level.setBlock(pos.set(x, box.minY(), z), surface.defaultBlockState(), Block.UPDATE_CLIENTS);
                for (int y = box.minY() - 1; y > box.minY() - 20; y--) {
                    BlockState state = level.getBlockState(pos.set(x, y, z));
                    if (state.getFluidState().isEmpty() && !state.canBeReplaced()) continue;
                    level.setBlock(pos, Blocks.DIRT.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    @SuppressWarnings("deprecation")
    final void put(int x, int y, int z, BlockState state) {
        BlockPos pos = world(x, y, z);
        if (!chunk.isInside(pos)) return;
        level.setBlock(pos, state.rotate(rotation), Block.UPDATE_CLIENTS);

        // These connect to their neighbors, which Minecraft works out once the chunk is complete
        Block block = state.getBlock();
        if (block instanceof CrossCollisionBlock || block instanceof WallBlock || block instanceof StairBlock) {
            level.getChunk(pos).markPosForPostprocessing(pos);
        }
    }

    static ResourceLocation loot(String name) {
        return new ResourceLocation(NukeMod.MOD_ID, "chests/" + name);
    }

    final void put(int x, int y, int z, Block block) {
        put(x, y, z, block.defaultBlockState());
    }

    final void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                for (int y = y0; y <= y1; y++) put(x, y, z, state);
            }
        }
    }

    final void stairs(int x, int y, int z, Block block, Direction up) {
        put(x, y, z, block.defaultBlockState().setValue(StairBlock.FACING, up));
    }

    /** A ladder that hangs on the block behind it. */
    final void ladder(int x, int y0, int y1, int z, Direction awayFromWall) {
        for (int y = y0; y <= y1; y++) put(x, y, z, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, awayFromWall));
    }

    final void bed(int x, int y, int z, Direction toHead, Block bed) {
        BlockState state = bed.defaultBlockState().setValue(BedBlock.FACING, toHead);
        put(x, y, z, state.setValue(BedBlock.PART, BedPart.FOOT));
        put(x + toHead.getStepX(), y, z + toHead.getStepZ(), state.setValue(BedBlock.PART, BedPart.HEAD));
    }

    /** Puts one inhabitant here, which never despawns. It doesn't bring a group, as that needs finished chunks. */
    final void inhabitant(EntityType<? extends Mob> type, int x, int y, int z) {
        inhabitant(type, x, y, z, mob -> { });
    }

    /** The same, with something to do to it first, such as giving it a helmet. */
    final <T extends Mob> void inhabitant(EntityType<T> type, int x, int y, int z, Consumer<T> prepare) {
        BlockPos pos = world(x, y, z);
        if (!chunk.isInside(pos)) return;
        T mob = type.create(level.getLevel());
        if (mob == null) return;
        mob.setPersistenceRequired();
        mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, hash(x, 90, z) * 360, 0);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE,
                mob instanceof SmartZombieEntity ? new SmartZombieSpawning.PackMember(level.getRandom()) : new Packs.Member(), null);
        prepare.accept(mob);
        level.addFreshEntityWithPassengers(mob);
    }

    /** A wrecked suit of power armor. */
    final void wreckedSuit(int x, int y, int z, Direction facing) {
        BlockPos pos = world(x, y, z);
        if (!chunk.isInside(pos)) return;
        PowerArmorSuit suit = PowerArmorItems.SUIT.get().create(level.getLevel());
        if (suit == null) return;
        suit.wreck();
        suit.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, rotation.rotate(facing).toYRot(), 0);
        level.addFreshEntity(suit);
    }

    /** Someone who lives here and stays within the radius. */
    final void resident(Survivor.Role role, int x, int y, int z, int radius) {
        BlockPos pos = world(x, y, z);
        if (!chunk.isInside(pos)) return;
        Survivor survivor = CreatureTypes.SURVIVOR.get().create(level.getLevel());
        if (survivor == null) return;
        survivor.setPersistenceRequired();
        survivor.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, hash(x, 90, z) * 360, 0);
        survivor.settle(role, pos, radius);
        survivor.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null, null);
        level.addFreshEntityWithPassengers(survivor);
    }

    final void door(int x, int y, int z, Block door, Direction inward) {
        BlockState state = door.defaultBlockState().setValue(DoorBlock.FACING, inward);
        put(x, y, z, state);
        put(x, y + 1, z, state.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    /** Large letters on the given side of a block, or between two blocks if x is a half. */
    final void text(double x, int y, int z, Direction side, Component text, float scale) {
        Direction turned = rotation.rotate(side);
        BlockPos a = world((int) Math.floor(x), y, z), b = world((int) Math.ceil(x), y, z);
        bigText(a, (a.getX() + b.getX()) / 2.0 + 0.5 + turned.getStepX() * 0.53, a.getY() + 0.12, (a.getZ() + b.getZ()) / 2.0 + 0.5 + turned.getStepZ() * 0.53,
                turned.toYRot(), text, scale, 0);
    }

    final void chest(int x, int y, int z, Direction facing, ResourceLocation loot) {
        put(x, y, z, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing));
        BlockPos pos = world(x, y, z);
        if (chunk.isInside(pos) && level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity container) {
            container.setLootTable(loot, seed ^ pos.asLong());
        }
    }

    /**
     * Letters far larger than a sign has. This takes a position in the world: the middle of the bottom
     * edge. A line is a quarter of a block high at scale 1. The background is a color, or 0 for none.
     * The block it hangs on decides which chunk places it, as the letters may stick out into the next one.
     */
    final void bigText(BlockPos on, double x, double y, double z, float yaw, Component text, float scale, int background) {
        if (!chunk.isInside(on)) return;
        Display.TextDisplay display = EntityType.TEXT_DISPLAY.create(level.getLevel());
        if (display == null) return;

        CompoundTag tag = new CompoundTag();
        tag.putString("text", Component.Serializer.toJson(text));
        tag.putString("alignment", "center");
        tag.putInt("background", background);
        tag.putInt("line_width", 1000);
        tag.putFloat("view_range", 2);
        CompoundTag transformation = new CompoundTag();
        transformation.put("translation", floats(0, 0, 0));
        transformation.put("left_rotation", floats(0, 0, 0, 1));
        transformation.put("right_rotation", floats(0, 0, 0, 1));
        transformation.put("scale", floats(scale, scale, scale));
        tag.put("transformation", transformation);
        display.load(tag);
        display.moveTo(x, y, z, yaw, 0);
        level.addFreshEntity(display);
    }

    private static ListTag floats(float... values) {
        ListTag list = new ListTag();
        for (float value : values) list.add(FloatTag.valueOf(value));
        return list;
    }

    // A rusted wreck, 3 wide and 6 long, standing on the given height
    final void car(int x0, int z0, int ground, boolean alongZ, Block color) {
        for (int side = 0; side < 3; side++) {
            for (int length = 0; length < 6; length++) {
                int x = x0 + (alongZ ? side : length);
                int z = z0 + (alongZ ? length : side);
                boolean wheel = side != 1 && (length == 1 || length == 4);
                Block body = hash(x, 82, z) < 0.2f ? WastelandMaterials.SCRAP_HEAP.get() : color;
                put(x, ground + 1, z, (wheel ? Blocks.COAL_BLOCK : body).defaultBlockState());
                boolean cabin = length >= 2 && length <= 4;
                if (cabin && hash(x, 81, z) < 0.75f) {
                    put(x, ground + 2, z, side == 1 && length == 3 ? color.defaultBlockState()
                            : Blocks.GRAY_STAINED_GLASS.defaultBlockState());
                }
            }
        }
    }

    // Mostly the given block, with some damaged ones mixed in
    final BlockState worn(Block block, int x, int y, int z) {
        float roll = hash(x, y + 300, z);
        if (roll > 0.14f) return block.defaultBlockState();
        if (block == Blocks.STONE_BRICKS) return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        if (block == Blocks.SPRUCE_PLANKS) return Blocks.COARSE_DIRT.defaultBlockState();
        return (roll < 0.05f ? Blocks.COBBLESTONE : roll < 0.1f ? Blocks.ANDESITE : Blocks.STONE).defaultBlockState();
    }

    final boolean isHole(int x, int y, int z, float amount) {
        return smooth(x, y, z, 4) < amount;
    }

    /** A random number from 0 to 1 that is always the same for the same position. */
    final float hash(int x, int y, int z) {
        long h = seed + x * 0x9E3779B97F4A7C15L + y * 0xC2B2AE3D27D4EB4FL + z * 0x165667B19E3779F9L;
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return ((h ^ (h >>> 31)) >>> 40) / (float) (1 << 24);
    }

    /** Like {@link #hash}, but nearby positions get similar numbers. */
    final float smooth(int x, int y, int z, int scale) {
        int cx = Math.floorDiv(x, scale), cy = Math.floorDiv(y, scale), cz = Math.floorDiv(z, scale);
        float fx = (float) Mth.smoothstep(Math.floorMod(x, scale) / (double) scale);
        float fy = (float) Mth.smoothstep(Math.floorMod(y, scale) / (double) scale);
        float fz = (float) Mth.smoothstep(Math.floorMod(z, scale) / (double) scale);
        return (float) Mth.lerp3(fx, fy, fz,
                hash(cx, cy, cz), hash(cx + 1, cy, cz), hash(cx, cy + 1, cz), hash(cx + 1, cy + 1, cz),
                hash(cx, cy, cz + 1), hash(cx + 1, cy, cz + 1), hash(cx, cy + 1, cz + 1), hash(cx + 1, cy + 1, cz + 1));
    }
}
