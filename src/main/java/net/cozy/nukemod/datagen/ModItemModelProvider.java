package net.cozy.nukemod.datagen;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.item.PlutoniumItems;
import net.cozy.nukemod.item.UraniumItems;
import net.minecraft.data.PackOutput;
import net.minecraftforge.client.model.generators.ItemModelProvider;
import net.minecraftforge.common.data.ExistingFileHelper;

public class ModItemModelProvider extends ItemModelProvider {

    public ModItemModelProvider(PackOutput output, ExistingFileHelper helper) {
        super(output, NukeMod.MOD_ID, helper);
    }

    @Override
    protected void registerModels() {
        // Uranium items
        basicItem(UraniumItems.RAW_URANIUM.get());
        basicItem(UraniumItems.URANIUM_INGOT.get());
        basicItem(UraniumItems.URANIUM_SWORD.get());
        basicItem(UraniumItems.URANIUM_CHISEL.get());
        basicItem(UraniumItems.URANIUM_AXE.get());
        basicItem(UraniumItems.URANIUM_SHOVEL.get());


        // Plutonium items
        basicItem(PlutoniumItems.PLUTONIUM_INGOT.get());


    }
}
