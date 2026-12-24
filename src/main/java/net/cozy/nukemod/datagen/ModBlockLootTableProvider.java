package net.cozy.nukemod.datagen;

import net.cozy.nukemod.block.UraniumBlocks;
import net.cozy.nukemod.item.UraniumItems;
import net.cozy.nukemod.materials.WastelandMaterials;
import net.cozy.nukemod.wasteland.plants.MutfruitBushBlock;
import net.cozy.nukemod.wasteland.plants.WastelandPlants;
import net.cozy.nukemod.wasteland.caves.IrradiatedCaves;
import net.cozy.nukemod.wasteland.regions.RegionBlocks;
import net.minecraft.advancements.critereon.StatePropertiesPredicate;
import net.minecraft.world.item.Items;
import net.cozy.nukemod.reactor.ReactorTypes;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

import java.util.HashMap;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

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
        this.dropSelf(UraniumBlocks.RADIOACTIVE_URANIUM_ORE.get());

        // Ores drop raw uranium (2-5, with fortune and silk touch support)
        this.add(UraniumBlocks.URANIUM_ORE.get(),
                block -> createOreDrops(UraniumBlocks.URANIUM_ORE.get(), UraniumItems.RAW_URANIUM.get(), 2, 3));

        this.add(UraniumBlocks.URANIUM_DEEPSLATE_ORE.get(),
                block -> createOreDrops(UraniumBlocks.URANIUM_DEEPSLATE_ORE.get(), UraniumItems.RAW_URANIUM.get(), 3, 5));

        this.dropSelf(ReactorTypes.REACTOR.get());
        this.dropSelf(WastelandMaterials.LEAD_BLOCK.get());
        this.dropSelf(WastelandMaterials.GRAPHITE_BLOCK.get());
        this.dropSelf(WastelandMaterials.TRINITITE_LAMP.get());
        oreDrops(WastelandMaterials.LEAD_ORE.get(), WastelandMaterials.RAW_LEAD.get(), 1, 1);
        oreDrops(WastelandMaterials.DEEPSLATE_LEAD_ORE.get(), WastelandMaterials.RAW_LEAD.get(), 1, 1);
        oreDrops(WastelandMaterials.SCRAP_HEAP.get(), WastelandMaterials.SCRAP_METAL.get(), 2, 4);
        oreDrops(WastelandMaterials.TRINITITE.get(), WastelandMaterials.TRINITITE_SHARD.get(), 1, 2);

        dropSelf(RegionBlocks.GLASSED_SAND.get());
        dropSelf(RegionBlocks.TOXIC_SLUDGE.get());
        dropSelf(RegionBlocks.CHARRED_SOIL.get());
        dropSelf(RegionBlocks.CHARRED_FENCE.get());
        oreDrops(RegionBlocks.WASTE_BARREL.get(), WastelandMaterials.SCRAP_METAL.get(), 1, 3);
        for (Block log : List.of(RegionBlocks.CHARRED_LOG.get(), RegionBlocks.CHARRED_WOOD.get(), RegionBlocks.SMOLDERING_LOG.get())) {
            oreDrops(log, Items.CHARCOAL, 1, 1);
        }
        plants();

        dropSelf(IrradiatedCaves.STONE.get());
        dropSelf(IrradiatedCaves.DEEPSLATE.get());
        oreDrops(IrradiatedCaves.CRYSTAL.get(), IrradiatedCaves.SHARD.get(), 1, 3);
        oreDrops(IrradiatedCaves.CRYSTAL_BLOCK.get(), IrradiatedCaves.SHARD.get(), 1, 2);
        add(IrradiatedCaves.GLOW_THREADS.get(), block -> createSilkTouchOrShearsDispatchTable(block,
                applyExplosionCondition(block, LootItem.lootTableItem(Items.STRING)).when(LootItemRandomChanceCondition.randomChance(0.3f))));
    }


    private void plants() {
        dropSelf(WastelandPlants.GLOWING_MUSHROOM.get());
        add(WastelandPlants.MUSHROOM_CAP.get(), block -> createMushroomBlockDrop(block, WastelandPlants.MUSHROOM.get()));
        dropWhenSilkTouch(WastelandPlants.MUSHROOM_STEM.get());

        Block grain = WastelandPlants.RAZORGRAIN_CROP.get(), tatos = WastelandPlants.TATO_CROP.get(), bush = WastelandPlants.MUTFRUIT_BUSH.get();
        add(grain, createCropDrops(grain, WastelandPlants.RAZORGRAIN.get(), WastelandPlants.RAZORGRAIN_SEEDS.get(), hasAge(grain, CropBlock.AGE, 7)));
        // One tato to plant again, and a few more when ripe
        add(tatos, applyExplosionDecay(tatos, LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(WastelandPlants.TATO.get())))
                .withPool(LootPool.lootPool().when(hasAge(tatos, CropBlock.AGE, 7)).add(LootItem.lootTableItem(WastelandPlants.TATO.get())
                        .apply(ApplyBonusCount.addBonusBinomialDistributionCount(Enchantments.BLOCK_FORTUNE, 0.5714286f, 3))))));
        add(bush, applyExplosionDecay(bush, LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(WastelandPlants.MUTFRUIT.get())))
                .withPool(LootPool.lootPool().when(hasAge(bush, MutfruitBushBlock.AGE, MutfruitBushBlock.RIPE)).add(LootItem.lootTableItem(WastelandPlants.MUTFRUIT.get())
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2)))))));
    }

    private static LootItemCondition.Builder hasAge(Block block, IntegerProperty property, int age) {
        return LootItemBlockStatePropertyCondition.hasBlockStateProperties(block)
                .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(property, age));
    }

    private void oreDrops(Block block, Item item, int minDrops, int maxDrops) {
        this.add(block, b -> createOreDrops(b, item, minDrops, maxDrops));
    }

    // Helper method to create loot tables for ore blocks that drop items with fortune and silk touch support
    protected LootTable.Builder createOreDrops(Block oreBlock, Item item, int minDrops, int maxDrops) {
        return createSilkTouchDispatchTable(
                oreBlock,
                this.applyExplosionDecay(
                        oreBlock,
                        LootItem.lootTableItem(item)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(minDrops, maxDrops)))
                                .apply(ApplyBonusCount.addOreBonusCount(Enchantments.BLOCK_FORTUNE))));

    }




    @Override
    protected Iterable<Block> getKnownBlocks() {
        return Stream.of(UraniumBlocks.BLOCKS, WastelandPlants.BLOCKS, RegionBlocks.BLOCKS, IrradiatedCaves.BLOCKS, WastelandMaterials.BLOCKS, ReactorTypes.BLOCKS)
                .flatMap(blocks -> blocks.getEntries().stream()).map(e -> e.get())
                .filter(block -> block != WastelandMaterials.ASH.get()).toList();
    }
}
