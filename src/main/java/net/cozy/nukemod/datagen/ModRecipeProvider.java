package net.cozy.nukemod.datagen;

import net.cozy.nukemod.block.UraniumBlocks;
import net.cozy.nukemod.item.UraniumItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.*;
import net.minecraftforge.common.crafting.conditions.IConditionBuilder;

import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

public class ModRecipeProvider extends RecipeProvider implements IConditionBuilder {
    public ModRecipeProvider(PackOutput pOutput, CompletableFuture<HolderLookup.Provider> pRegistries) {
        super(pOutput);
    }

    @Override
    protected void buildRecipes(Consumer<FinishedRecipe> pWriter) {
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, UraniumBlocks.URANIUM_BLOCK.get())
                .pattern("AAA")
                .pattern("AAA")
                .pattern("AAA")
                .define('A', UraniumItems.URANIUM_INGOT.get())
                .unlockedBy(getHasName(UraniumItems.URANIUM_INGOT.get()), has(UraniumItems.URANIUM_INGOT.get())).save(pWriter);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, UraniumItems.URANIUM_INGOT.get(), 9)
                .requires(UraniumBlocks.URANIUM_BLOCK.get())
                .unlockedBy(getHasName(UraniumBlocks.URANIUM_BLOCK.get()), has(UraniumBlocks.URANIUM_BLOCK.get())).save(pWriter);

    }
}



