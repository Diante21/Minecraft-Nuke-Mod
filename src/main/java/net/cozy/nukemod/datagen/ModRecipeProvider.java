package net.cozy.nukemod.datagen;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.block.UraniumBlocks;
import net.cozy.nukemod.item.PlutoniumItems;
import net.cozy.nukemod.item.UraniumItems;
import net.cozy.nukemod.materials.WastelandMaterials;
import net.cozy.nukemod.creatures.animals.RadFoods;
import net.cozy.nukemod.wasteland.plants.WastelandPlants;
import net.cozy.nukemod.wasteland.caves.IrradiatedCaves;
import net.cozy.nukemod.wasteland.regions.RegionBlocks;
import net.cozy.nukemod.reactor.ReactorTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.*;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.common.crafting.conditions.IConditionBuilder;

import java.util.List;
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

        toolRecipes(pRecipeOutput, UraniumItems.URANIUM_INGOT.get(), UraniumItems.URANIUM_SWORD.get(),
                UraniumItems.URANIUM_AXE.get(), UraniumItems.URANIUM_SHOVEL.get());
        toolRecipes(pRecipeOutput, PlutoniumItems.PLUTONIUM_INGOT.get(), PlutoniumItems.PLUTONIUM_SWORD.get(),
                PlutoniumItems.PLUTONIUM_AXE.get(), PlutoniumItems.PLUTONIUM_SHOVEL.get());
        materialRecipes(pRecipeOutput);
        plantRecipes(pRecipeOutput);

        // Rad crystals are another way to get uranium
        Item crystal = IrradiatedCaves.SHARD.get();
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, IrradiatedCaves.CRYSTAL_BLOCK.get())
                .pattern("AA").pattern("AA").define('A', crystal).unlockedBy(getHasName(crystal), has(crystal)).save(pRecipeOutput);
        List<ItemLike> crystals = List.of(IrradiatedCaves.CRYSTAL_BLOCK.get());
        oreSmelting(pRecipeOutput, crystals, RecipeCategory.MISC, UraniumItems.URANIUM_INGOT.get(), 0.5f, 200, "uranium_ingot_from_crystals");
        oreBlasting(pRecipeOutput, crystals, RecipeCategory.MISC, UraniumItems.URANIUM_INGOT.get(), 0.5f, 100, "uranium_ingot_from_crystals_blasting");
    }

    // Baking a tato is in src/main/resources, with the other cooked food
    private static void plantRecipes(Consumer<FinishedRecipe> out) {
        Item mushroom = WastelandPlants.MUSHROOM.get(), grain = WastelandPlants.RAZORGRAIN.get(), tato = WastelandPlants.TATO.get();
        ShapedRecipeBuilder.shaped(RecipeCategory.FOOD, RadFoods.RAZORGRAIN_BREAD.get())
                .pattern("AAA").define('A', grain).unlockedBy(getHasName(grain), has(grain)).save(out);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, RadFoods.WASTELAND_STEW.get())
                .requires(mushroom).requires(tato).requires(grain).requires(WastelandPlants.MUTFRUIT.get()).requires(Items.BOWL)
                .unlockedBy(getHasName(mushroom), has(mushroom)).save(out);
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, WastelandPlants.MUSHROOM_CAP.get())
                .pattern("AA").pattern("AA").define('A', mushroom).unlockedBy(getHasName(mushroom), has(mushroom)).save(out);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.SUGAR).requires(WastelandPlants.MUTFRUIT.get(), 2)
                .unlockedBy(getHasName(WastelandPlants.MUTFRUIT.get()), has(WastelandPlants.MUTFRUIT.get()))
                .save(out, NukeMod.MOD_ID + ":sugar_from_mutfruit");
    }

    private static void materialRecipes(Consumer<FinishedRecipe> out) {
        // Lead
        Item lead = WastelandMaterials.LEAD_INGOT.get();
        List<ItemLike> leadOres = List.of(WastelandMaterials.RAW_LEAD.get(), WastelandMaterials.LEAD_ORE.get(),
                WastelandMaterials.DEEPSLATE_LEAD_ORE.get());
        oreSmelting(out, leadOres, RecipeCategory.MISC, lead, 0.5f, 200, "lead_ingot_from_smelting");
        oreBlasting(out, leadOres, RecipeCategory.MISC, lead, 0.5f, 100, "lead_ingot_from_blasting");
        storageBlock(out, lead, WastelandMaterials.LEAD_BLOCK.get());
        hazmat(out, Items.LEATHER_HELMET, WastelandMaterials.HAZMAT_HELMET.get());
        hazmat(out, Items.LEATHER_CHESTPLATE, WastelandMaterials.HAZMAT_CHESTPLATE.get());
        hazmat(out, Items.LEATHER_LEGGINGS, WastelandMaterials.HAZMAT_LEGGINGS.get());
        hazmat(out, Items.LEATHER_BOOTS, WastelandMaterials.HAZMAT_BOOTS.get());

        // Scrap metal. Smelting it into iron nuggets is in src/main/resources, because this can't make more than one item.
        Item scrap = WastelandMaterials.SCRAP_METAL.get();
        toolRecipe(out, RecipeCategory.COMBAT, scrap, WastelandMaterials.SCRAP_MACHETE.get(), "A", "A", "S");
        toolRecipe(out, RecipeCategory.TOOLS, scrap, WastelandMaterials.SCRAP_AXE.get(), "AA", "AS", " S");
        toolRecipe(out, RecipeCategory.TOOLS, scrap, WastelandMaterials.SCRAP_PICKAXE.get(), "AAA", " S ", " S ");
        armor(out, scrap, WastelandMaterials.SCRAP_HELMET.get(), "AAA", "A A");
        armor(out, scrap, WastelandMaterials.SCRAP_CHESTPLATE.get(), "A A", "AAA", "AAA");
        armor(out, scrap, WastelandMaterials.SCRAP_LEGGINGS.get(), "AAA", "A A", "A A");
        armor(out, scrap, WastelandMaterials.SCRAP_BOOTS.get(), "A A", "A A");

        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, WastelandMaterials.DREADCLAW_GAUNTLET.get())
                .pattern("TTT").pattern("SLS")
                .define('T', WastelandMaterials.DREADCLAW_TALON.get()).define('S', scrap).define('L', Items.LEATHER)
                .unlockedBy("has_talon", has(WastelandMaterials.DREADCLAW_TALON.get())).save(out);

        // Graphite
        Item graphite = WastelandMaterials.GRAPHITE.get();
        oreSmelting(out, List.of(RegionBlocks.GLASSED_SAND.get()), RecipeCategory.BUILDING_BLOCKS, Items.GLASS, 0.1f, 200, "glass_from_smelting");
        oreSmelting(out, List.of(Items.COAL), RecipeCategory.MISC, graphite, 0.1f, 200, "graphite_from_smelting");
        oreBlasting(out, List.of(Items.COAL), RecipeCategory.MISC, graphite, 0.1f, 100, "graphite_from_blasting");
        storageBlock(out, graphite, WastelandMaterials.GRAPHITE_BLOCK.get());

        // Breeder reactor, and smelting what it makes
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ReactorTypes.REACTOR.get())
                .pattern("LGL").pattern("GUG").pattern("LFL")
                .define('L', WastelandMaterials.LEAD_BLOCK.get())
                .define('G', WastelandMaterials.GRAPHITE_BLOCK.get())
                .define('U', UraniumBlocks.URANIUM_BLOCK.get())
                .define('F', Items.BLAST_FURNACE)
                .unlockedBy(getHasName(graphite), has(graphite)).save(out);
        List<ItemLike> rawPlutonium = List.of(PlutoniumItems.RAW_PLUTONIUM.get());
        oreSmelting(out, rawPlutonium, RecipeCategory.MISC, PlutoniumItems.PLUTONIUM_INGOT.get(), 1, 200, "plutonium_ingot_from_smelting");
        oreBlasting(out, rawPlutonium, RecipeCategory.MISC, PlutoniumItems.PLUTONIUM_INGOT.get(), 1, 100, "plutonium_ingot_from_blasting");

        // Trinitite
        Item shard = WastelandMaterials.TRINITITE_SHARD.get();
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, WastelandMaterials.TRINITITE_LAMP.get())
                .pattern(" T ").pattern("TLT").pattern(" T ")
                .define('T', shard).define('L', lead)
                .unlockedBy(getHasName(shard), has(shard)).save(out);
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, WastelandMaterials.TRINITITE_ARROW.get(), 8)
                .pattern("AAA").pattern("ATA").pattern("AAA")
                .define('T', shard).define('A', Items.ARROW)
                .unlockedBy(getHasName(shard), has(shard)).save(out);
        trinititeArmor(out, Items.DIAMOND_HELMET, WastelandMaterials.TRINITITE_HELMET.get());
        trinititeArmor(out, Items.DIAMOND_CHESTPLATE, WastelandMaterials.TRINITITE_CHESTPLATE.get());
        trinititeArmor(out, Items.DIAMOND_LEGGINGS, WastelandMaterials.TRINITITE_LEGGINGS.get());
        trinititeArmor(out, Items.DIAMOND_BOOTS, WastelandMaterials.TRINITITE_BOOTS.get());
    }

    private static void storageBlock(Consumer<FinishedRecipe> out, Item item, ItemLike block) {
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, block)
                .pattern("AAA").pattern("AAA").pattern("AAA").define('A', item)
                .unlockedBy(getHasName(item), has(item)).save(out);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, item, 9).requires(block)
                .unlockedBy(getHasName(block), has(block)).save(out, NukeMod.MOD_ID + ":" + getItemName(item) + "_from_block");
    }

    // A leather piece with lead sewn in
    private static void hazmat(Consumer<FinishedRecipe> out, Item leather, Item result) {
        Item lead = WastelandMaterials.LEAD_INGOT.get();
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, result)
                .pattern(" L ").pattern("LAL").pattern(" L ").define('L', lead).define('A', leather)
                .unlockedBy(getHasName(lead), has(lead)).save(out);
    }

    // A diamond piece coated in trinitite and lined with lead
    private static void trinititeArmor(Consumer<FinishedRecipe> out, Item diamond, Item result) {
        Item shard = WastelandMaterials.TRINITITE_SHARD.get();
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, result)
                .pattern("TLT").pattern("TAT").pattern("TLT")
                .define('T', shard).define('L', WastelandMaterials.LEAD_INGOT.get()).define('A', diamond)
                .unlockedBy(getHasName(shard), has(shard)).save(out);
    }

    private static void armor(Consumer<FinishedRecipe> out, Item material, Item result, String... pattern) {
        ShapedRecipeBuilder builder = ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, result);
        for (String row : pattern) builder.pattern(row);
        builder.define('A', material).unlockedBy(getHasName(material), has(material)).save(out);
    }

    // The same shapes as vanilla tools
    private static void toolRecipes(Consumer<FinishedRecipe> pRecipeOutput, Item ingot, Item sword, Item axe, Item shovel) {
        toolRecipe(pRecipeOutput, RecipeCategory.COMBAT, ingot, sword, "A", "A", "S");
        toolRecipe(pRecipeOutput, RecipeCategory.TOOLS, ingot, axe, "AA", "AS", " S");
        toolRecipe(pRecipeOutput, RecipeCategory.TOOLS, ingot, shovel, "A", "S", "S");
    }

    private static void toolRecipe(Consumer<FinishedRecipe> pRecipeOutput, RecipeCategory category, Item ingot, Item tool, String... pattern) {
        ShapedRecipeBuilder builder = ShapedRecipeBuilder.shaped(category, tool);
        for (String row : pattern) builder.pattern(row);
        builder.define('A', ingot)
                .define('S', Items.STICK)
                .unlockedBy(getHasName(ingot), has(ingot))
                .save(pRecipeOutput);
    }

    protected static void oreSmelting(Consumer<FinishedRecipe> pRecipeOutput, List<ItemLike> pIngredients, RecipeCategory pCategory,
                                      ItemLike pResult, float pExperience, int pCookingTime, String pGroup) {
        for (ItemLike ingredient : pIngredients) {
            SimpleCookingRecipeBuilder.smelting(Ingredient.of(ingredient), pCategory, pResult, pExperience, pCookingTime)
                    .unlockedBy(getHasName(ingredient), has(ingredient))
                    .save(pRecipeOutput, NukeMod.MOD_ID + ":smelting/" + pGroup + "/" + BuiltInRegistries.ITEM.getKey(ingredient.asItem()).getPath());
        }
    }

    protected static void oreBlasting(Consumer<FinishedRecipe> pRecipeOutput, List<ItemLike> pIngredients, RecipeCategory pCategory,
                                      ItemLike pResult, float pExperience, int pCookingTime, String pGroup) {
        for (ItemLike ingredient : pIngredients) {
            SimpleCookingRecipeBuilder.blasting(Ingredient.of(ingredient), pCategory, pResult, pExperience, pCookingTime)
                    .unlockedBy(getHasName(ingredient), has(ingredient))
                    .save(pRecipeOutput, NukeMod.MOD_ID + ":blasting/" + pGroup + "/" + BuiltInRegistries.ITEM.getKey(ingredient.asItem()).getPath());
        }
    }

    protected static void smithingTransform(Consumer<FinishedRecipe> pRecipeOutput, Item pTemplate, Item pBase,
                                            Item pAddition, RecipeCategory pCategory, Item pResult, String pName) {
        SmithingTransformRecipeBuilder.smithing(
                        Ingredient.of(pTemplate),
                        Ingredient.of(pBase),
                        Ingredient.of(pAddition),
                        pCategory,
                        pResult)
                .unlocks(getHasName(pAddition), has(pAddition))
                .save(pRecipeOutput, NukeMod.MOD_ID + ":smithing/" + pName);
    }

}



