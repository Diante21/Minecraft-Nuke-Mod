package net.cozy.nukemod.wasteland;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.cozy.nukemod.NukeMod;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.biome.AmbientParticleSettings;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSpecialEffects;
import net.minecraftforge.common.world.BiomeModifier;
import net.minecraftforge.common.world.ModifiableBiomeInfo;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Recolors biomes to look like a nuclear wasteland and adds drifting ash.
 * The colors are set in data/nukemod/forge/biome_modifier/wasteland_look.json.
 */
public record WastelandBiomeModifier(HolderSet<Biome> biomes, int sky, int fog, int water, int waterFog,
                                     int grass, int foliage, float ash,
                                     ParticleOptions particle) implements BiomeModifier {

    // Colors are written as "#RRGGBB" in the JSON file
    private static final Codec<Integer> COLOR = Codec.STRING.comapFlatMap(text -> {
        if (!text.matches("#[0-9a-fA-F]{6}")) {
            return DataResult.error(() -> "Expected a color like #RRGGBB, got " + text);
        }
        return DataResult.success(Integer.parseInt(text.substring(1), 16));
    }, color -> String.format("#%06X", color));

    private static final DeferredRegister<Codec<? extends BiomeModifier>> SERIALIZERS =
            DeferredRegister.create(ForgeRegistries.Keys.BIOME_MODIFIER_SERIALIZERS, NukeMod.MOD_ID);

    private static final RegistryObject<Codec<WastelandBiomeModifier>> CODEC = SERIALIZERS.register("wasteland",
            () -> RecordCodecBuilder.create(instance -> instance.group(
                    Biome.LIST_CODEC.fieldOf("biomes").forGetter(WastelandBiomeModifier::biomes),
                    COLOR.fieldOf("sky").forGetter(WastelandBiomeModifier::sky),
                    COLOR.fieldOf("fog").forGetter(WastelandBiomeModifier::fog),
                    COLOR.fieldOf("water").forGetter(WastelandBiomeModifier::water),
                    COLOR.fieldOf("water_fog").forGetter(WastelandBiomeModifier::waterFog),
                    COLOR.fieldOf("grass").forGetter(WastelandBiomeModifier::grass),
                    COLOR.fieldOf("foliage").forGetter(WastelandBiomeModifier::foliage),
                    Codec.floatRange(0, 1).fieldOf("ash").forGetter(WastelandBiomeModifier::ash),
                    ParticleTypes.CODEC.optionalFieldOf("particle", ParticleTypes.ASH).forGetter(WastelandBiomeModifier::particle)
            ).apply(instance, WastelandBiomeModifier::new)));

    public static void register(IEventBus eventBus) {
        SERIALIZERS.register(eventBus);
    }

    @Override
    public void modify(Holder<Biome> biome, Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder builder) {
        if (phase != Phase.MODIFY || !biomes.contains(biome)) return;

        var effects = builder.getSpecialEffects();
        effects.skyColor(sky)
                .fogColor(fog)
                .waterColor(water)
                .waterFogColor(waterFog)
                .grassColorOverride(grass)
                .grassColorModifier(BiomeSpecialEffects.GrassColorModifier.NONE)
                .foliageColorOverride(foliage);
        if (ash > 0) {
            effects.ambientParticle(new AmbientParticleSettings(particle, ash));
        }
    }

    @Override
    public Codec<? extends BiomeModifier> codec() {
        return CODEC.get();
    }
}
