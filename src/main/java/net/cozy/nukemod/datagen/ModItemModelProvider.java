package net.cozy.nukemod.datagen;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.item.PlutoniumItems;
import net.cozy.nukemod.item.UraniumItems;
import net.cozy.nukemod.materials.WastelandMaterials;
import net.cozy.nukemod.creatures.animals.RadFoods;
import net.cozy.nukemod.wasteland.plants.WastelandPlants;
import net.minecraft.data.PackOutput;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TieredItem;
import net.minecraftforge.client.model.generators.ItemModelProvider;
import net.minecraftforge.common.data.ExistingFileHelper;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;

public class ModItemModelProvider extends ItemModelProvider {

    public ModItemModelProvider(PackOutput output, ExistingFileHelper helper) {
        super(output, NukeMod.MOD_ID, helper);
    }

    @Override
    protected void registerModels() {
        // Uranium items
        basicItem(UraniumItems.RAW_URANIUM.get());
        basicItem(UraniumItems.URANIUM_INGOT.get());
        heldTool(UraniumItems.URANIUM_SWORD.get());
        basicItem(UraniumItems.URANIUM_CHISEL.get());
        heldTool(UraniumItems.URANIUM_AXE.get());
        heldTool(UraniumItems.URANIUM_SHOVEL.get());


        // Plutonium items
        basicItem(PlutoniumItems.PLUTONIUM_INGOT.get());
        basicItem(PlutoniumItems.RAW_PLUTONIUM.get());
        basicItem(net.cozy.nukemod.wasteland.caves.IrradiatedCaves.SHARD.get());
        heldTool(PlutoniumItems.PLUTONIUM_SWORD.get());
        heldTool(PlutoniumItems.PLUTONIUM_AXE.get());
        heldTool(PlutoniumItems.PLUTONIUM_SHOVEL.get());

        // Lead, scrap, graphite and trinitite. Block items get theirs from ModBlockStateProvider.
        for (RegistryObject<Item> entry : WastelandMaterials.ITEMS.getEntries()) {
            Item item = entry.get();
            if (item instanceof TieredItem) heldTool(item);
            else if (!(item instanceof BlockItem)) basicItem(item);
        }

        for (RegistryObject<Item> item : List.of(WastelandPlants.TATO, WastelandPlants.MUTFRUIT, WastelandPlants.RAZORGRAIN,
                WastelandPlants.RAZORGRAIN_SEEDS, RadFoods.BAKED_TATO, RadFoods.RAZORGRAIN_BREAD, RadFoods.WASTELAND_STEW)) {
            basicItem(item.get());
        }
        withExistingParent("glowing_mushroom", mcLoc("item/generated")).texture("layer0", modLoc("block/glowing_mushroom"));
    }

    // Held by the handle like vanilla tools, instead of flat like an ingot
    private void heldTool(Item item) {
        String name = ForgeRegistries.ITEMS.getKey(item).getPath();
        withExistingParent(name, mcLoc("item/handheld")).texture("layer0", modLoc("item/" + name));
    }
}
