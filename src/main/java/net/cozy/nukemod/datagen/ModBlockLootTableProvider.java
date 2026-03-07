package net.cozy.nukemod.datagen;

import net.cozy.nukemod.block.UraniumBlocks;
import net.cozy.nukemod.item.UraniumItems;
import net.minecraft.advancements.critereon.EnchantmentPredicate;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.MatchTool;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.Set;

// This class is responsible for generating loot tables for our mod's blocks
public class ModBlockLootTableProvider extends BlockLootSubProvider {

    protected ModBlockLootTableProvider() {
        // IMPORTANT: this map must be mutable, because BlockLootSubProvider writes generated tables into it.
        super(Set.of(), FeatureFlags.REGISTRY.allFlags(), new HashMap<>());
    }

    @Override
    protected void generate() {
        // Blocks that just drop themselves
        this.dropSelf(UraniumBlocks.URANIUM_BLOCK.get());
        this.dropSelf(UraniumBlocks.URANIUM_BRICK_BLOCK.get());
        this.dropSelf(UraniumBlocks.RADIOACTIVE_URANIUM_BLOCK.get());

        // Ores drop raw uranium (2-5, with fortune and silk touch support)
        this.add(UraniumBlocks.URANIUM_ORE.get(),
                block -> createOreDrops(UraniumBlocks.URANIUM_ORE.get(), UraniumItems.RAW_URANIUM.get(), 2, 3));

        this.add(UraniumBlocks.URANIUM_DEEPSLATE_ORE.get(),
                block -> createOreDrops(UraniumBlocks.URANIUM_DEEPSLATE_ORE.get(), UraniumItems.RAW_URANIUM.get(), 3, 5));

    }

    protected LootTable.Builder createOreDrops(Block oreBlock, Item item, int minDrops, int maxDrops) {
        return this.createSilkTouchDispatchTable(
                oreBlock,
                this.applyExplosionDecay(
                        oreBlock,
                        LootItem.lootTableItem(item)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(minDrops, maxDrops)))
                                .apply(ApplyBonusCount.addOreBonusCount(Enchantments.f_44987_))));

    }




    @Override
    protected Iterable<Block> getKnownBlocks() {
        return UraniumBlocks.BLOCKS.getEntries().stream().map(e -> e.get()).toList();
    }
}
