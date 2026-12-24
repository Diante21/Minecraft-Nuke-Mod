package net.cozy.nukemod.radiation;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.creatures.GlowingOneEntity;
import net.cozy.nukemod.materials.WastelandMaterials;
import net.cozy.nukemod.reactor.ReactorBlock;
import net.cozy.nukemod.wasteland.caves.IrradiatedCaves;
import net.cozy.nukemod.wasteland.regions.Region;
import net.cozy.nukemod.wasteland.storm.RadStorm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/** Works out how many rads per second a player is taking in right now, before Rad-X. */
final class RadiationSources {

    // --- Tune these to taste (rads per second) ---
    private static final float IN_WATER = 1;
    private static final float UNDER_WATER = 2;
    private static final float TOXIC_WATER = 3;      // on top of that, in a toxic swamp or irradiated cave
    private static final float IRRADIATED_CAVES = 0.4f; // everywhere inside them
    private static final float RAIN = 0.5f;
    private static final float STORM = 1;
    private static final float BLOCKS_MAX = 30;
    private static final float CARRIED_MAX = 5;
    private static final int BLOCK_RANGE = 6;
    private static final float GLOWING_ONE = 8;      // at 1 block away, falling off with distance squared
    private static final int GLOWING_ONE_RANGE = 10;
    private static final float THROUGH_LEAD = 0.1f;  // what gets through each lead block in the way

    // Strength of radioactive blocks, at 1 block away. It falls off with distance squared.
    private static final Map<String, Float> BLOCKS = Map.of(
            "radioactive_uranium_ore", 12f,
            "uranium_block", 8f,
            "uranium_ore", 1.5f,
            "uranium_deepslate_ore", 1.5f,
            "uranium_brick_block", 1f,
            "trinitite", 0.7f,
            "toxic_sludge", 0.3f,
            "waste_barrel", 1.5f,
            "rad_crystal", 0.7f,
            "rad_crystal_block", 1f);

    // Rads per second for each carried item
    private static final Map<String, Float> ITEMS = Map.ofEntries(
            Map.entry("radioactive_uranium_ore", 0.3f),
            Map.entry("uranium_block", 0.1f),
            Map.entry("uranium_ore", 0.03f),
            Map.entry("uranium_deepslate_ore", 0.03f),
            Map.entry("raw_uranium", 0.02f),
            Map.entry("uranium_ingot", 0.01f),
            Map.entry("trinitite", 0.02f),
            Map.entry("trinitite_shard", 0.01f),
            Map.entry("rad_crystal_shard", 0.005f),
            Map.entry("rad_crystal", 0.01f),
            Map.entry("rad_crystal_block", 0.02f),
            Map.entry("raw_plutonium", 0.04f),
            Map.entry("plutonium_ingot", 0.03f));

    private static Map<Block, Float> blockStrength;
    private static Map<Item, Float> itemStrength;

    private RadiationSources() {
    }

    static float ratePerSecond(Player player) {
        Level level = player.level();
        float rate = 0;

        // The wasteland's water and rain are only in the Overworld
        if (level.dimension() == Level.OVERWORLD) {
            if (player.isEyeInFluid(FluidTags.WATER)) {
                rate += UNDER_WATER;
            } else if (player.isInWater()) {
                rate += IN_WATER;
            }
            Holder<Biome> biome = level.getBiome(player.blockPosition());
            boolean caves = biome.is(IrradiatedCaves.BIOME);
            if (caves) rate += IRRADIATED_CAVES;
            if (player.isInWater() && (caves || Region.of(biome) == Region.TOXIC_SWAMP)) rate += TOXIC_WATER;
            if (RadStorm.isRaging(level)) {
                if (RadStorm.isOutside(player)) rate += RadStorm.RADS_PER_SECOND;
            } else if (level.isRainingAt(player.blockPosition()) || level.isRainingAt(BlockPos.containing(player.getEyePosition()))) {
                rate += level.isThundering() ? STORM : RAIN;
            }
        }
        return rate + nearbyBlocks(player) + carried(player) + RadioactiveWeapons.heldRads(player) + glowingOnes(player);
    }

    private static float nearbyBlocks(Player player) {
        Level level = player.level();
        double x = player.getX(), y = player.getY() + 1, z = player.getZ();
        BlockPos center = player.blockPosition();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        float total = 0;

        for (int dx = -BLOCK_RANGE; dx <= BLOCK_RANGE; dx++) {
            for (int dy = -BLOCK_RANGE; dy <= BLOCK_RANGE; dy++) {
                for (int dz = -BLOCK_RANGE; dz <= BLOCK_RANGE; dz++) {
                    pos.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (!level.isLoaded(pos)) continue;
                    BlockState state = level.getBlockState(pos);
                    Float strength = strength(state);
                    if (strength == null || strength == 0) continue;
                    double distanceSq = pos.distToCenterSqr(x, y, z);
                    total += strength / (float) Math.max(1, distanceSq)
                            * throughLead(level, new Vec3(x, y, z), Vec3.atCenterOf(pos));
                }
            }
        }
        return Math.min(total, BLOCKS_MAX);
    }

    static boolean isRadioactive(BlockState state) {
        Float strength = strength(state);
        return strength != null && strength > 0;
    }

    @Nullable
    private static Float strength(BlockState state) {
        if (blockStrength == null) blockStrength = lookUp(BLOCKS, ForgeRegistries.BLOCKS::getValue);
        return state.getBlock() instanceof ReactorBlock ? (Float) ReactorBlock.radiation(state) : blockStrength.get(state.getBlock());
    }

    // How much radiation gets past the lead blocks on the line between two points
    private static float throughLead(Level level, Vec3 from, Vec3 to) {
        Vec3 line = to.subtract(from);
        int steps = Mth.ceil(line.length() * 4);
        float factor = 1;
        BlockPos last = null;
        for (int i = 1; i < steps; i++) {
            BlockPos pos = BlockPos.containing(from.add(line.scale(i / (double) steps)));
            if (pos.equals(last)) continue;
            last = pos;
            if (level.getBlockState(pos).is(WastelandMaterials.LEAD_BLOCK.get())) factor *= THROUGH_LEAD;
        }
        return factor;
    }

    private static float glowingOnes(Player player) {
        float total = 0;
        for (GlowingOneEntity glowing : player.level().getEntitiesOfClass(GlowingOneEntity.class,
                player.getBoundingBox().inflate(GLOWING_ONE_RANGE), GlowingOneEntity::isAlive)) {
            total += GLOWING_ONE / (float) Math.max(1, glowing.distanceToSqr(player))
                    * throughLead(player.level(), player.position().add(0, 1, 0), glowing.position().add(0, 1, 0));
        }
        return Math.min(total, BLOCKS_MAX);
    }

    private static float carried(Player player) {
        if (itemStrength == null) itemStrength = lookUp(ITEMS, ForgeRegistries.ITEMS::getValue);
        float total = 0;
        for (ItemStack stack : player.getInventory().items) total += strength(stack);
        for (ItemStack stack : player.getInventory().offhand) total += strength(stack);
        return Math.min(total, CARRIED_MAX);
    }

    private static float strength(ItemStack stack) {
        Float strength = itemStrength.get(stack.getItem());
        return strength == null ? 0 : strength * stack.getCount();
    }

    private static <T> Map<T, Float> lookUp(Map<String, Float> names, java.util.function.Function<ResourceLocation, T> registry) {
        Map<T, Float> result = new HashMap<>();
        names.forEach((name, strength) -> {
            T value = registry.apply(new ResourceLocation(NukeMod.MOD_ID, name));
            if (value != null) result.put(value, strength);
        });
        return result;
    }
}
