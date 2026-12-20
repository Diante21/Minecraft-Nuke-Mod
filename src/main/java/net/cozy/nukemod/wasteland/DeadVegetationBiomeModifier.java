package net.cozy.nukemod.wasteland;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraftforge.common.world.BiomeModifier;
import net.minecraftforge.common.world.ModifiableBiomeInfo;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Swaps tree features for dead trees, and removes other plants. Dead trees keep the original
 * placement, so forests stay dense and plains stay sparse.
 * Configured in data/nukemod/forge/biome_modifier/dead_vegetation.json.
 *
 * @param deadTrees tree feature to replace -> log the dead trees are made of
 * @param remove    features to remove completely
 */
public record DeadVegetationBiomeModifier(HolderSet<Biome> biomes, Map<ResourceLocation, Block> deadTrees,
                                          List<ResourceLocation> remove) implements BiomeModifier {

    public static final Codec<DeadVegetationBiomeModifier> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Biome.LIST_CODEC.fieldOf("biomes").forGetter(DeadVegetationBiomeModifier::biomes),
            Codec.unboundedMap(ResourceLocation.CODEC, BuiltInRegistries.BLOCK.byNameCodec())
                    .fieldOf("dead_trees").forGetter(DeadVegetationBiomeModifier::deadTrees),
            ResourceLocation.CODEC.listOf().fieldOf("remove").forGetter(DeadVegetationBiomeModifier::remove)
    ).apply(instance, DeadVegetationBiomeModifier::new));

    // Biomes that share a tree feature must also share its replacement: Minecraft compares them by identity
    private static final Map<PlacedFeature, Holder<PlacedFeature>> REPLACEMENTS =
            Collections.synchronizedMap(new WeakHashMap<>());

    @Override
    public void modify(Holder<Biome> biome, Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder builder) {
        if (phase != Phase.AFTER_EVERYTHING || !biomes.contains(biome)) return;

        List<Holder<PlacedFeature>> features =
                builder.getGenerationSettings().getFeatures(GenerationStep.Decoration.VEGETAL_DECORATION);

        features.removeIf(feature -> feature.unwrapKey().filter(key -> remove.contains(key.location())).isPresent());
        features.replaceAll(feature -> feature.unwrapKey()
                .filter(key -> deadTrees.containsKey(key.location()))
                .map(key -> replacement(feature.value(), key.location()))
                .orElse(feature));
    }

    private Holder<PlacedFeature> replacement(PlacedFeature original, ResourceLocation name) {
        return REPLACEMENTS.computeIfAbsent(original, feature -> {
            var config = new DeadTreeFeature.Config(deadTrees.get(name), name.toString());
            var tree = new ConfiguredFeature<>(WastelandWorldgen.DEAD_TREE.get(), config);
            return Holder.direct(new PlacedFeature(Holder.direct(tree), List.copyOf(feature.placement())));
        });
    }

    @Override
    public Codec<? extends BiomeModifier> codec() {
        return WastelandWorldgen.DEAD_VEGETATION.get();
    }
}
