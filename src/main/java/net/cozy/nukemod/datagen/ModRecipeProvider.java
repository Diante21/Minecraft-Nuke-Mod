package net.cozy.nukemod.datagen;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.block.UraniumBlocks;
import net.cozy.nukemod.item.UraniumItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.*;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.common.crafting.conditions.IConditionBuilder;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

public class ModRecipeProvider extends RecipeProvider implements IConditionBuilder {
    public ModRecipeProvider(PackOutput pOutput) {
        super(pOutput);
    }

    @Override
    protected void buildRecipes(Consumer<FinishedRecipe> pRecipeOutput) {
        List<ItemLike> URANIUM_SMELTABLES = List.of(UraniumItems.RAW_URANIUM.get(),
                UraniumBlocks.URANIUM_BLOCK.get(), UraniumBlocks.URANIUM_DEEPSLATE_ORE.get());

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, UraniumBlocks.URANIUM_BLOCK.get())
                .pattern("AAA")
                .pattern("AAA")
                .pattern("AAA")
                .define('A', UraniumItems.URANIUM_INGOT.get())
                .unlockedBy(getHasName(UraniumItems.URANIUM_INGOT.get()), has(UraniumItems.URANIUM_INGOT.get()))
                .save(pRecipeOutput);

        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, UraniumItems.URANIUM_INGOT.get(), 9)
                .requires(UraniumBlocks.URANIUM_BLOCK.get())
                .unlockedBy(getHasName(UraniumBlocks.URANIUM_BLOCK.get()), has(UraniumBlocks.URANIUM_BLOCK.get()))
                .save(pRecipeOutput, NukeMod.MOD_ID + ":uranium_block_to_ingots");

        oreSmelting(pRecipeOutput, URANIUM_SMELTABLES, RecipeCategory.MISC, UraniumItems.URANIUM_INGOT.get(), 0.25f, 200, "uranium_ingot_from_smelting");
        oreBlasting(pRecipeOutput, URANIUM_SMELTABLES, RecipeCategory.MISC, UraniumItems.URANIUM_INGOT.get(), 0.25f, 100, "uranium_ingot_from_blasting");

    }
}



