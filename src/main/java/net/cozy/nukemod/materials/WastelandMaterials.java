package net.cozy.nukemod.materials;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.wasteland.storm.AshBlock;
import net.cozy.nukemod.item.UraniumCreativeModeTab;
import net.minecraft.network.chat.Component;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.common.ForgeTier;
import net.minecraft.tags.BlockTags;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Supplier;

/**
 * Lead (protection from radiation), scrap metal (cheap gear from the ruins), graphite (for the
 * breeder reactor) and trinitite (glass from blast craters).
 */
public final class WastelandMaterials {

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, NukeMod.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, NukeMod.MOD_ID);

    // Better than stone, worse than iron
    private static final Tier SCRAP_TIER = new ForgeTier(1, 180, 5, 1.5f, 8, BlockTags.NEEDS_STONE_TOOL,
            () -> Ingredient.of(WastelandMaterials.SCRAP_METAL.get()));

    // Less damage than uranium, but much faster
    private static final Tier TALON_TIER = new ForgeTier(3, 900, 8, 2, 12, BlockTags.NEEDS_DIAMOND_TOOL,
            () -> Ingredient.of(WastelandMaterials.DREADCLAW_TALON.get()));

    // ---------------------------------------------------------------- lead

    public static final RegistryObject<Item> RAW_LEAD = item("raw_lead");
    public static final RegistryObject<Item> LEAD_INGOT = item("lead_ingot");
    public static final RegistryObject<Block> LEAD_ORE = block("lead_ore",
            () -> new DropExperienceBlock(hard(3, SoundType.STONE), UniformInt.of(0, 1)));
    public static final RegistryObject<Block> DEEPSLATE_LEAD_ORE = block("deepslate_lead_ore",
            () -> new DropExperienceBlock(hard(4.5f, SoundType.DEEPSLATE), UniformInt.of(0, 1)));
    /** Stops most of the radiation that has to pass through it. See RadiationSources. */
    public static final RegistryObject<Block> LEAD_BLOCK = block("lead_block", () -> new Block(hard(5, SoundType.METAL)));

    public static final RegistryObject<Item> HAZMAT_HELMET = armor("hazmat_helmet", ArmorSet.HAZMAT, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> HAZMAT_CHESTPLATE = armor("hazmat_chestplate", ArmorSet.HAZMAT, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> HAZMAT_LEGGINGS = armor("hazmat_leggings", ArmorSet.HAZMAT, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> HAZMAT_BOOTS = armor("hazmat_boots", ArmorSet.HAZMAT, ArmorItem.Type.BOOTS);

    // ---------------------------------------------------------------- scrap metal

    public static final RegistryObject<Item> SCRAP_METAL = item("scrap_metal");
    public static final RegistryObject<Block> SCRAP_HEAP = block("scrap_heap",
            () -> new Block(BlockBehaviour.Properties.of().strength(2).sound(SoundType.CHAIN)));

    public static final RegistryObject<Item> SCRAP_MACHETE = ITEMS.register("scrap_machete",
            () -> new SwordItem(SCRAP_TIER, 3, -2.4f, new Item.Properties()));
    public static final RegistryObject<Item> SCRAP_AXE = ITEMS.register("scrap_axe",
            () -> new AxeItem(SCRAP_TIER, 6, -3.2f, new Item.Properties()));
    public static final RegistryObject<Item> SCRAP_PICKAXE = ITEMS.register("scrap_pickaxe",
            () -> new PickaxeItem(SCRAP_TIER, 1, -2.8f, new Item.Properties()));
    public static final RegistryObject<Item> SCRAP_HELMET = armor("scrap_helmet", ArmorSet.SCRAP, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> SCRAP_CHESTPLATE = armor("scrap_chestplate", ArmorSet.SCRAP, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> SCRAP_LEGGINGS = armor("scrap_leggings", ArmorSet.SCRAP, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> SCRAP_BOOTS = armor("scrap_boots", ArmorSet.SCRAP, ArmorItem.Type.BOOTS);

    // ---------------------------------------------------------------- graphite

    public static final RegistryObject<Item> GRAPHITE = item("graphite");
    public static final RegistryObject<Block> GRAPHITE_BLOCK = block("graphite_block", () -> new Block(hard(4, SoundType.BASALT)));

    // ---------------------------------------------------------------- trinitite

    public static final RegistryObject<Item> TRINITITE_SHARD = item("trinitite_shard");
    public static final RegistryObject<Block> TRINITITE = block("trinitite",
            () -> new Block(hard(1.5f, SoundType.GLASS).lightLevel(state -> 6)));
    /** Lined with lead, so it isn't radioactive. */
    public static final RegistryObject<Block> TRINITITE_LAMP = block("trinitite_lamp",
            () -> new Block(BlockBehaviour.Properties.of().strength(1).sound(SoundType.GLASS).lightLevel(state -> 15)));
    public static final RegistryObject<Item> TRINITITE_ARROW = ITEMS.register("trinitite_arrow",
            () -> new TrinititeArrowItem(new Item.Properties()));

    public static final RegistryObject<Item> TRINITITE_HELMET = armor("trinitite_helmet", ArmorSet.TRINITITE, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> TRINITITE_CHESTPLATE = armor("trinitite_chestplate", ArmorSet.TRINITITE, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> TRINITITE_LEGGINGS = armor("trinitite_leggings", ArmorSet.TRINITITE, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> TRINITITE_BOOTS = armor("trinitite_boots", ArmorSet.TRINITITE, ArmorItem.Type.BOOTS);

    // ---------------------------------------------------------------- trophies

    public static final RegistryObject<Item> DREADCLAW_TALON = item("dreadclaw_talon");
    public static final RegistryObject<Item> DREADCLAW_GAUNTLET = ITEMS.register("dreadclaw_gauntlet",
            () -> new SwordItem(TALON_TIER, 3, -1.6f, new Item.Properties()));

    // ---------------------------------------------------------------- ash

    public static final RegistryObject<Block> ASH = block("ash", () -> new AshBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_GRAY).strength(0.1f).sound(SoundType.SAND).noCollission().replaceable()
            .randomTicks().pushReaction(PushReaction.DESTROY).noLootTable()));

    // Everything above, in the same order
    public static final RegistryObject<CreativeModeTab> TAB = UraniumCreativeModeTab.CREATIVE_MODE_TABS.register("materials_tab",
            () -> CreativeModeTab.builder()
                    .icon(() -> LEAD_INGOT.get().getDefaultInstance())
                    .title(Component.translatable("creativetab.nukemod.materials_tab"))
                    .displayItems((parameters, output) -> ITEMS.getEntries().forEach(item -> output.accept(item.get())))
                    .build());

    private WastelandMaterials() {
    }

    /** Call before the creative tabs are registered. */
    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
        ITEMS.register(eventBus);
    }

    private static BlockBehaviour.Properties hard(float strength, SoundType sound) {
        return BlockBehaviour.Properties.of().strength(strength, 6).requiresCorrectToolForDrops().sound(sound);
    }

    private static RegistryObject<Item> item(String name) {
        return ITEMS.register(name, () -> new Item(new Item.Properties()));
    }

    private static RegistryObject<Item> armor(String name, ArmorSet set, ArmorItem.Type type) {
        return ITEMS.register(name, () -> new WastelandArmorItem(set, type));
    }

    private static RegistryObject<Block> block(String name, Supplier<Block> block) {
        RegistryObject<Block> registered = BLOCKS.register(name, block);
        ITEMS.register(name, () -> new BlockItem(registered.get(), new Item.Properties()));
        return registered;
    }
}
