package net.cozy.nukemod.item;

import net.cozy.nukemod.reactor.ReactorTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraftforge.registries.RegistryObject;

public class PlutoniumCreativeModeTab {

    public static final RegistryObject<CreativeModeTab> PLUTONIUM_ITEM_TAB =
            UraniumCreativeModeTab.CREATIVE_MODE_TABS.register("plutonium_items_tab",
                    () -> CreativeModeTab.builder()
                            .icon(() -> PlutoniumItems.PLUTONIUM_INGOT.get().getDefaultInstance())
                            .title(Component.translatable("creativetab.nukemod.plutonium_items_tab"))
                            .displayItems((itemDisplayParameters, output) -> {
                                output.accept(ReactorTypes.REACTOR_ITEM.get());
                                output.accept(PlutoniumItems.PLUTONIUM_INGOT.get());
                                output.accept(PlutoniumItems.RAW_PLUTONIUM.get());
                                output.accept(PlutoniumItems.PLUTONIUM_SWORD.get());
                                output.accept(PlutoniumItems.PLUTONIUM_AXE.get());
                                output.accept(PlutoniumItems.PLUTONIUM_SHOVEL.get());
                                output.accept(PlutoniumItems.PLUTONIUM_HELMET.get());
                                output.accept(PlutoniumItems.PLUTONIUM_CHESTPLATE.get());
                                output.accept(PlutoniumItems.PLUTONIUM_LEGGINGS.get());
                                output.accept(PlutoniumItems.PLUTONIUM_BOOTS.get());
                            })
                            .build());

    /** Loads this class, which adds the tab. Call before the tabs are registered. */
    public static void register() {
    }
}
