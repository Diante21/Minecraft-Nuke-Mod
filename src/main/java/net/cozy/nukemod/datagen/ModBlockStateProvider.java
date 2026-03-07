package net.cozy.nukemod.datagen;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.block.UraniumBlocks;
import net.minecraft.data.PackOutput;

import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.model.generators.BlockStateProvider;
import net.minecraftforge.common.data.ExistingFileHelper;
import net.minecraftforge.registries.RegistryObject;

// This class is responsible for generating block states and models for our mod's blocks
public class ModBlockStateProvider extends BlockStateProvider {
    public ModBlockStateProvider(PackOutput output, ExistingFileHelper helper) {
        super(output, NukeMod.MOD_ID, helper);
    }

    @Override
    protected void registerStatesAndModels() {
        blockWithItem(UraniumBlocks.URANIUM_BLOCK);
        blockWithItem(UraniumBlocks.URANIUM_BRICK_BLOCK);
        blockWithItem(UraniumBlocks.RADIOACTIVE_URANIUM_BLOCK);

        // Ores
        blockWithItem(UraniumBlocks.URANIUM_ORE);
        blockWithItem(UraniumBlocks.URANIUM_DEEPSLATE_ORE);

    }

    // Helper method to generate block states and models for a block that drops itself
    public void blockWithItem(RegistryObject<Block> blockRegistryObject) {
        simpleBlockWithItem(blockRegistryObject.get(), cubeAll(blockRegistryObject.get()));
    }

}
