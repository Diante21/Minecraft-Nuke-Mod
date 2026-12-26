package net.cozy.nukemod.labs;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.joml.Vector3f;

import java.util.Locale;

/**
 * The two countries whose war ended the world, and the company that started it. Their names are only in the language file and in the
 * records (loot_tables/lore), so they are easy to change.
 */
public enum Nation {
    /** Arc weapons, and a serum against radiation that made the ghouls. */
    AURELIA("aurelian", 0x4C8DF0),
    /** Heavy bombs, and a soldier program that made the super mutants. */
    KORVATH("korvathi", 0xE04030),
    /** Sold shelters to both, then fired the first missiles to fill them. Its owner wants to rule what is left. */
    CRANEWELL("cranewell", 0xF0C040);

    /** How the names of its items, loot and structures start. */
    public final String adjective;
    public final int color;

    Nation(String adjective, int color) {
        this.adjective = adjective;
        this.color = color;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public MutableComponent displayName() {
        return Component.translatable("nation.nukemod." + id()).withStyle(style -> style.withColor(color));
    }

    public DustParticleOptions dust(float size) {
        return new DustParticleOptions(new Vector3f((color >> 16) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f), size);
    }
}
