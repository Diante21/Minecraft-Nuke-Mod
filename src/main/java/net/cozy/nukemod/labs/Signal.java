package net.cozy.nukemod.labs;

import net.cozy.nukemod.NukeMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.levelgen.structure.Structure;

import java.util.Locale;

/** What the Lab Tracker can listen for. The names are those of the structures, and the order is saved in the item. */
public enum Signal {
    AURELIAN_LAB(Nation.AURELIA, "landmarks"),
    KORVATHI_LAB(Nation.KORVATH, "landmarks"),
    /** Needs a keycard from one of that country's small labs. */
    AURELIAN_MAIN_LAB(Nation.AURELIA, "main_labs"),
    KORVATHI_MAIN_LAB(Nation.KORVATH, "main_labs"),
    /** Needs the launch keys from both main labs. */
    CRANE_TOWER(Nation.CRANEWELL, "main_labs");

    public final Nation nation;
    /** The structure set it belongs to. */
    public final String set;

    Signal(Nation nation, String set) {
        this.nation = nation;
        this.set = set;
    }

    public ResourceKey<Structure> structure() {
        return ResourceKey.create(Registries.STRUCTURE, new ResourceLocation(NukeMod.MOD_ID, name().toLowerCase(Locale.ROOT)));
    }

    public MutableComponent displayName() {
        return Component.translatable("signal.nukemod." + name().toLowerCase(Locale.ROOT)).withStyle(style -> style.withColor(nation.color));
    }

    boolean isSmallLab() {
        return this == AURELIAN_LAB || this == KORVATHI_LAB;
    }

    boolean isAvailable(Player player) {
        if (isSmallLab() || player.getAbilities().instabuild) return true;
        if (this == CRANE_TOWER) return has(player, LabItems.launchKeyOf(Nation.AURELIA)) && has(player, LabItems.launchKeyOf(Nation.KORVATH));
        return has(player, LabItems.keycardOf(nation));
    }

    /** The next one this player can listen for. */
    Signal next(Player player) {
        Signal next = this;
        do {
            next = values()[(next.ordinal() + 1) % values().length];
        } while (!next.isAvailable(player));
        return next;
    }

    private static boolean has(Player player, Item item) {
        return player.getInventory().countItem(item) > 0;
    }
}
