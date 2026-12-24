package net.cozy.nukemod.reactor;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.reactor.client.ReactorScreen;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Registers the breeder reactor: its block, item, contents and screen. */
public final class ReactorTypes {

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, NukeMod.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, NukeMod.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, NukeMod.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, NukeMod.MOD_ID);

    public static final RegistryObject<Block> REACTOR = BLOCKS.register("breeder_reactor",
            () -> new ReactorBlock(BlockBehaviour.Properties.of().strength(5, 6).requiresCorrectToolForDrops()
                    .sound(SoundType.METAL).lightLevel(state -> state.getValue(ReactorBlock.LIT) ? 10 : 0)));
    public static final RegistryObject<Item> REACTOR_ITEM = ITEMS.register("breeder_reactor",
            () -> new ReactorBlock.ReactorItem(REACTOR.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<ReactorBlockEntity>> BLOCK_ENTITY = BLOCK_ENTITIES.register("breeder_reactor",
            () -> BlockEntityType.Builder.of(ReactorBlockEntity::new, REACTOR.get()).build(null));
    public static final RegistryObject<MenuType<ReactorMenu>> MENU = MENUS.register("breeder_reactor",
            () -> new MenuType<>(ReactorMenu::new, FeatureFlags.VANILLA_SET));

    private ReactorTypes() {
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
        ITEMS.register(eventBus);
        BLOCK_ENTITIES.register(eventBus);
        MENUS.register(eventBus);
    }

    @Mod.EventBusSubscriber(modid = NukeMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static final class Client {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> MenuScreens.register(MENU.get(), ReactorScreen::new));
        }
    }
}
