package net.cozy.nukemod.wasteland.regions;

import net.cozy.nukemod.NukeMod;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;

import javax.annotation.Nullable;
import java.util.Locale;

/** The special parts of the wasteland. Each is a biome of its own. */
public enum Region {
    GLASSED_DESERT, TOXIC_SWAMP, BURNED_FOREST;

    public final ResourceKey<Biome> biome =
            ResourceKey.create(Registries.BIOME, new ResourceLocation(NukeMod.MOD_ID, name().toLowerCase(Locale.ROOT)));

    /** The region a biome belongs to, or null for the ordinary wasteland. */
    @Nullable
    public static Region of(Holder<Biome> biome) {
        for (Region region : values()) if (biome.is(region.biome)) return region;
        return null;
    }
}
