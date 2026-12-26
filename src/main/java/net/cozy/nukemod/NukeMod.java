package net.cozy.nukemod;

import com.mojang.logging.LogUtils;
import net.cozy.nukemod.block.UraniumBlocks;
import net.cozy.nukemod.entities.ModEntities;
import net.cozy.nukemod.guide.GuideNetwork;
import net.cozy.nukemod.item.PlutoniumCreativeModeTab;
import net.cozy.nukemod.item.PlutoniumItems;
import net.cozy.nukemod.labs.LabItems;
import net.cozy.nukemod.launch.LaunchNetwork;
import net.cozy.nukemod.powerarmor.PowerArmorItems;
import net.cozy.nukemod.powerarmor.PowerArmorNetwork;
import net.cozy.nukemod.materials.WastelandMaterials;
import net.cozy.nukemod.nn.zombies.SmartZombieEntity;
import net.cozy.nukemod.radiation.RadiationItems;
import net.cozy.nukemod.creatures.CreatureTypes;
import net.cozy.nukemod.creatures.animals.MutantAnimals;
import net.cozy.nukemod.creatures.animals.RadFoods;
import net.cozy.nukemod.radiation.RadiationNetwork;
import net.cozy.nukemod.reactor.ReactorTypes;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.cozy.nukemod.item.UraniumCreativeModeTab;
import net.cozy.nukemod.item.UraniumItems;
import net.cozy.nukemod.sounds.ModSounds;
import net.cozy.nukemod.textures.NukeModParticles;
import net.cozy.nukemod.wasteland.WastelandBiomeModifier;
import net.cozy.nukemod.wasteland.WastelandWorldgen;
import net.cozy.nukemod.wasteland.storm.StormNetwork;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

// The value here should match an entry in the META-INF/mods.toml file
@Mod(NukeMod.MOD_ID)
public class NukeMod
{
    // Define mod id in a common place for everything to reference
    // Can only contain lowercase letters, numbers, and underscores, and must start with a letter
    public static final String MOD_ID = "nukemod";
    // Directly reference a slf4j logger
    public static final Logger  LOGGER = LogUtils.getLogger();

    public NukeMod(FMLJavaModLoadingContext context)
    {
        IEventBus modEventBus = context.getModEventBus();

        // Register the commonSetup method for modloadingw
        modEventBus.addListener(this::commonSetup);

        // Register ourselves for server and other game events we are interested in
        MinecraftForge.EVENT_BUS.register(this);


        PlutoniumCreativeModeTab.register();
        WastelandMaterials.register(modEventBus);
        LabItems.register(modEventBus);
        PowerArmorItems.register(modEventBus);
        UraniumCreativeModeTab.register(modEventBus);
        UraniumItems.register(modEventBus);
        UraniumBlocks.register(modEventBus);

        PlutoniumItems.register(modEventBus);
        ReactorTypes.register(modEventBus);

        NukeModParticles.register(modEventBus);

        ModSounds.register(modEventBus);

        ModEntities.register(modEventBus);

        WastelandBiomeModifier.register(modEventBus);
        WastelandWorldgen.register(modEventBus);

        RadiationItems.register(modEventBus);
        CreatureTypes.register(modEventBus);
        MutantAnimals.register();
        RadFoods.register(modEventBus);
        RadiationNetwork.register();
        StormNetwork.register();
        LaunchNetwork.register();
        PowerArmorNetwork.register();
        GuideNetwork.register();

        modEventBus.addListener(this::registerAttributes);

        // Register entity attributes

        // Register the item to a creative tab
        modEventBus.addListener(this::addCreative);

        // Register our mod's ForgeConfigSpec so that Forge can create and load the config file for us
        context.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    // Register the entity attributes for our custom entities
    private void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.SMART_ZOMBIE.get(), SmartZombieEntity.createAttributes().build());
    }

    private void commonSetup(final FMLCommonSetupEvent event)
    {

    }

    // block item to the building blocks tab
    private void addCreative(BuildCreativeModeTabContentsEvent event)
    {
        if(event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(UraniumItems.URANIUM_INGOT);
            event.accept(UraniumItems.RAW_URANIUM);
            event.accept(PlutoniumItems.PLUTONIUM_INGOT);
            event.accept(PlutoniumItems.RAW_PLUTONIUM);
        }

        if(event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) {
            event.accept(RadiationItems.RADAWAY);
            event.accept(RadiationItems.RAD_X);
        }

        if(event.getTabKey() == CreativeModeTabs.COMBAT){
            event.accept(UraniumItems.URANIUM_SWORD);
            event.accept(PlutoniumItems.PLUTONIUM_SWORD);
            event.accept(UraniumItems.URANIUM_HELMET);
            event.accept(UraniumItems.URANIUM_CHESTPLATE);
            event.accept(UraniumItems.URANIUM_LEGGINGS);
            event.accept(UraniumItems.URANIUM_BOOTS);
            event.accept(PlutoniumItems.PLUTONIUM_HELMET);
            event.accept(PlutoniumItems.PLUTONIUM_CHESTPLATE);
            event.accept(PlutoniumItems.PLUTONIUM_LEGGINGS);
            event.accept(PlutoniumItems.PLUTONIUM_BOOTS);
        }

        if(event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            event.accept(UraniumBlocks.URANIUM_BLOCK);
        }

        if(event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
            event.accept(UraniumBlocks.URANIUM_ORE);
            event.accept(UraniumBlocks.URANIUM_DEEPSLATE_ORE);
            event.accept(UraniumBlocks.URANIUM_BRICK_BLOCK);
            event.accept(UraniumBlocks.RADIOACTIVE_URANIUM_ORE);
        }

        if(event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES){
            event.accept(UraniumItems.URANIUM_CHISEL);
            event.accept(UraniumItems.URANIUM_AXE);
            event.accept(UraniumItems.URANIUM_SHOVEL);
            event.accept(PlutoniumItems.PLUTONIUM_AXE);
            event.accept(PlutoniumItems.PLUTONIUM_SHOVEL);
        }



    }

    // You can use SubscribeEvent and let the Event Bus discover methods to call
    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event)
    {

    }

    // You can use EventBusSubscriber to automatically register all static methods in the class annotated with @SubscribeEvent
    @Mod.EventBusSubscriber(modid = MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientModEvents
    {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event)
        {

        }
    }
}
