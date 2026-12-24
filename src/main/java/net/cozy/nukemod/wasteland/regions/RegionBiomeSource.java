package net.cozy.nukemod.wasteland.regions;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.wasteland.caves.CaveMap;
import net.cozy.nukemod.wasteland.caves.IrradiatedCaves;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.FeatureSorter;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Picks the same biomes as Minecraft, except inside the regions and the irradiated caves. It takes the place of Minecraft's own
 * when a world starts, so that worlds from before there were regions get them too, on new land.
 */
public class RegionBiomeSource extends BiomeSource {

    /** Land that regions can spread over. The rest, such as rivers and mountains, runs right through them. */
    private static final TagKey<Biome> OPEN_LAND = TagKey.create(Registries.BIOME, new ResourceLocation(NukeMod.MOD_ID, "regions_can_replace"));
    private static final TagKey<Biome> SWAMPS = TagKey.create(Registries.BIOME, new ResourceLocation(NukeMod.MOD_ID, "always_toxic"));
    private static final int SURFACE = 80; // height to look for the biome of the land at

    public static final Codec<RegionBiomeSource> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BiomeSource.CODEC.fieldOf("base").forGetter(source -> source.base),
            RegistryOps.retrieveGetter(Registries.BIOME)
    ).apply(instance, RegionBiomeSource::new));

    private record Places(RegionMap map, CaveMap caves, Set<Holder<Biome>> openLand, Set<Holder<Biome>> swamps) {
    }

    private final BiomeSource base;
    private final Map<Region, Holder<Biome>> biomes = new EnumMap<>(Region.class);
    private final Holder<Biome> caves;
    private volatile long seed;
    private volatile Places places;

    RegionBiomeSource(BiomeSource base, HolderGetter<Biome> registry) {
        this.base = base;
        for (Region region : Region.values()) biomes.put(region, registry.getOrThrow(region.biome));
        this.caves = registry.getOrThrow(IrradiatedCaves.BIOME);
    }

    @Override
    protected Codec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return Stream.of(base.possibleBiomes(), biomes.values(), List.of(caves)).flatMap(Collection::stream);
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        Holder<Biome> biome = base.getNoiseBiome(x, y, z, sampler);
        Places places = places(sampler);
        // Ancient cities stay as they are
        if (!biome.is(Biomes.DEEP_DARK) && places.caves.contains(QuartPos.toBlock(x), QuartPos.toBlock(y), QuartPos.toBlock(z), sampler)) return caves;

        boolean swamp = places.swamps.contains(biome);
        if (!swamp && !places.openLand.contains(biome)) return biome;
        Region region = places.map.at(QuartPos.toBlock(x), QuartPos.toBlock(z));
        if (region == null && swamp) region = Region.TOXIC_SWAMP;
        return region == null ? biome : biomes.get(region);
    }

    /** The region in the same part of the map, however far away, or null. */
    @Nullable
    RegionMap.Area nearest(int x, int z, Climate.Sampler sampler) {
        return places(sampler).map.nearest(x, z);
    }

    // Biomes have no tags yet when this is created
    private Places places(Climate.Sampler sampler) {
        Places result = places;
        if (result == null) {
            result = new Places(new RegionMap(seed, (x, z) ->
                    base.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(SURFACE), QuartPos.fromBlock(z), sampler)),
                    new CaveMap(seed), tagged(OPEN_LAND), tagged(SWAMPS));
            places = result;
        }
        return result;
    }

    private Set<Holder<Biome>> tagged(TagKey<Biome> tag) {
        return base.possibleBiomes().stream().filter(biome -> biome.is(tag)).collect(Collectors.toUnmodifiableSet());
    }

    @Mod.EventBusSubscriber(modid = NukeMod.MOD_ID)
    static final class Installer {

        // The Overworld doesn't exist yet at this point, only the plan for it
        @SubscribeEvent(priority = EventPriority.LOW)
        public static void onServerAboutToStart(ServerAboutToStartEvent event) {
            MinecraftServer server = event.getServer();
            LevelStem overworld = server.registryAccess().registryOrThrow(Registries.LEVEL_STEM).get(LevelStem.OVERWORLD);
            if (overworld == null || !(overworld.generator() instanceof NoiseBasedChunkGenerator generator)) return;
            if (generator.getBiomeSource() instanceof MultiNoiseBiomeSource) {
                install(generator, new RegionBiomeSource(generator.getBiomeSource(), server.registryAccess().lookupOrThrow(Registries.BIOME)));
            }
            if (generator.getBiomeSource() instanceof RegionBiomeSource source) {
                source.seed = server.getWorldData().worldGenOptions().seed();
                source.places = null;
            }
        }

        // "f_62137_" is ChunkGenerator.biomeSource and "f_223020_" is featuresPerStep, which is made from it
        private static void install(ChunkGenerator generator, RegionBiomeSource source) {
            Supplier<List<FeatureSorter.StepFeatureData>> features = Suppliers.memoize(() -> FeatureSorter.buildFeaturesPerStep(
                    List.copyOf(source.possibleBiomes()), biome -> generator.getBiomeGenerationSettings(biome).features(), true));
            try {
                ObfuscationReflectionHelper.setPrivateValue(ChunkGenerator.class, generator, features, "f_223020_");
                ObfuscationReflectionHelper.setPrivateValue(ChunkGenerator.class, generator, source, "f_62137_");
            } catch (RuntimeException e) {
                NukeMod.LOGGER.error("Could not add the wasteland regions to this world", e);
            }
        }
    }
}
