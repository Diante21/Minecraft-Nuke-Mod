package net.cozy.nukemod.item;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.block.UraniumBlocks;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class UraniumCreativeModeTab {

    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, NukeMod.MOD_ID);

    public static final RegistryObject<CreativeModeTab> URANIUM_ITEM_TAB = CREATIVE_MODE_TABS.register("uranium_items_tab",
            () -> CreativeModeTab.builder()
                    .icon(() -> UraniumItems.URANIUM_INGOT.get().getDefaultInstance())
                    .title(Component.translatable("creativetab.nukemod.uranium_items_tab"))
                    .displayItems((itemDisplayParameters, output) -> {
                        output.accept(UraniumItems.URANIUM_INGOT.get());
                        output.accept(UraniumItems.RAW_URANIUM.get());
                        output.accept(UraniumItems.URANIUM_CHISEL.get());
                        output.accept(UraniumItems.URANIUM_SWORD.get());
                        output.accept(UraniumItems.URANIUM_AXE.get());
                        output.accept(UraniumItems.URANIUM_SHOVEL.get());
                        output.accept(UraniumItems.URANIUM_HELMET.get());
                        output.accept(UraniumItems.URANIUM_CHESTPLATE.get());
                        output.accept(UraniumItems.URANIUM_LEGGINGS.get());
                        output.accept(UraniumItems.URANIUM_BOOTS.get());
                    })
                    .build());

    public static final RegistryObject<CreativeModeTab> URANIUM_BLOCKS_TAB = CREATIVE_MODE_TABS.register("uranium_blocks_tab",
            () -> CreativeModeTab.builder()
                    .icon(() -> UraniumBlocks.URANIUM_BLOCK.get().asItem().getDefaultInstance())
                    .title(Component.translatable("creativetab.nukemod.uranium_blocks_tab"))
                    .displayItems((itemDisplayParameters, output) -> {
                        output.accept(UraniumBlocks.URANIUM_ORE.get().asItem());
                        output.accept(UraniumBlocks.URANIUM_DEEPSLATE_ORE.get().asItem());
                        output.accept(UraniumBlocks.URANIUM_BLOCK.get().asItem());
                        output.accept(UraniumBlocks.URANIUM_BRICK_BLOCK.get().asItem());
                        output.accept(UraniumBlocks.RADIOACTIVE_URANIUM_ORE.get().asItem());
                    })
                    .build());

    public static void register(IEventBus eventBus) {
        CREATIVE_MODE_TABS.register(eventBus);
    }
}
