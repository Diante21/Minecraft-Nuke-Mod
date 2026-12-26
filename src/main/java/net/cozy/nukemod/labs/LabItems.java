package net.cozy.nukemod.labs;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.item.UraniumCreativeModeTab;
import net.cozy.nukemod.launch.LaunchConsoleBlock;
import net.cozy.nukemod.launch.NuclearMissile;
import net.cozy.nukemod.powerarmor.PowerArmorItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Supplier;

/** What the two countries left behind in their secret labs, and what the man who set them on each other did. */
public final class LabItems {

    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, NukeMod.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, NukeMod.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, NukeMod.MOD_ID);

    public static final RegistryObject<Item> TRACKER = ITEMS.register("lab_tracker", () -> new LabTracker(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> ARC_RIFLE = ITEMS.register("arc_rifle", ArcRifle::new);
    public static final RegistryObject<Item> ENERGY_CELL = ITEMS.register("energy_cell", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> HAMMERFALL = ITEMS.register("hammerfall_launcher", HammerfallLauncher::new);
    public static final RegistryObject<Item> MINI_NUKE = ITEMS.register("mini_nuke", () -> new Item(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> AURELIAN_KEYCARD = keycard(Nation.AURELIA);
    public static final RegistryObject<Item> KORVATHI_KEYCARD = keycard(Nation.KORVATH);
    public static final RegistryObject<Block> AURELIAN_READER = reader(Nation.AURELIA);
    public static final RegistryObject<Block> KORVATHI_READER = reader(Nation.KORVATH);

    public static final RegistryObject<Item> AURELIAN_LAUNCH_KEY = launchKey(Nation.AURELIA);
    public static final RegistryObject<Item> KORVATHI_LAUNCH_KEY = launchKey(Nation.KORVATH);
    public static final RegistryObject<Block> AURELIAN_SWITCH = block("aurelian_key_switch", () -> new KeySwitchBlock(Nation.AURELIA));
    public static final RegistryObject<Block> KORVATHI_SWITCH = block("korvathi_key_switch", () -> new KeySwitchBlock(Nation.KORVATH));
    public static final RegistryObject<Item> LAZARUS_SERUM = ITEMS.register("lazarus_serum", Serum::lazarus);
    public static final RegistryObject<Item> GOLIATH_SERUM = ITEMS.register("goliath_serum", Serum::goliath);
    public static final RegistryObject<Item> HOSTILE_TAKEOVER = ITEMS.register("hostile_takeover", GoldenRevolver::new);

    public static final RegistryObject<Block> LAUNCH_CONSOLE = block("launch_console", LaunchConsoleBlock::new);
    public static final RegistryObject<Item> WARHEAD = ITEMS.register("nuclear_warhead", () -> new HintItem(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC), "tooltip.nukemod.warhead"));
    public static final RegistryObject<EntityType<NuclearMissile>> MISSILE = ENTITIES.register("nuclear_missile",
            () -> EntityType.Builder.<NuclearMissile>of(NuclearMissile::new, MobCategory.MISC).sized(1.3f, 7)
                    .noSave().noSummon().fireImmune().clientTrackingRange(32).updateInterval(20).build("nuclear_missile"));

    public static final RegistryObject<EntityType<MiniNuke>> MINI_NUKE_ENTITY = ENTITIES.register("mini_nuke",
            () -> EntityType.Builder.<MiniNuke>of(MiniNuke::new, MobCategory.MISC).sized(0.4f, 0.4f)
                    .clientTrackingRange(8).updateInterval(2).build("mini_nuke"));

    // Everything above, in the same order
    public static final RegistryObject<CreativeModeTab> TAB = UraniumCreativeModeTab.CREATIVE_MODE_TABS.register("labs_tab",
            () -> CreativeModeTab.builder()
                    .icon(() -> ARC_RIFLE.get().getDefaultInstance())
                    .title(Component.translatable("creativetab.nukemod.labs_tab"))
                    .displayItems((parameters, output) -> {
                        ITEMS.getEntries().forEach(item -> output.accept(item.get()));
                        PowerArmorItems.ITEMS.getEntries().forEach(item -> output.accept(item.get()));
                    })
                    .build());

    private LabItems() {
    }

    /** Call before the creative tabs are registered. */
    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
        ITEMS.register(eventBus);
        ENTITIES.register(eventBus);
    }

    public static Item keycardOf(Nation nation) {
        return (nation == Nation.AURELIA ? AURELIAN_KEYCARD : KORVATHI_KEYCARD).get();
    }

    public static Block readerOf(Nation nation) {
        return (nation == Nation.AURELIA ? AURELIAN_READER : KORVATHI_READER).get();
    }

    public static Item launchKeyOf(Nation nation) {
        return (nation == Nation.AURELIA ? AURELIAN_LAUNCH_KEY : KORVATHI_LAUNCH_KEY).get();
    }

    private static RegistryObject<Item> keycard(Nation nation) {
        return ITEMS.register(nation.adjective + "_keycard", () -> new HintItem(keyProperties(Rarity.UNCOMMON), "tooltip.nukemod.keycard"));
    }

    private static RegistryObject<Item> launchKey(Nation nation) {
        return ITEMS.register(nation.adjective + "_launch_key", () -> new HintItem(keyProperties(Rarity.RARE), "tooltip.nukemod.launch_key"));
    }

    private static Item.Properties keyProperties(Rarity rarity) {
        return new Item.Properties().stacksTo(1).rarity(rarity).fireResistant();
    }

    // Says what it is good for
    private static class HintItem extends Item {
        private final String hint;

        HintItem(Properties properties, String hint) {
            super(properties);
            this.hint = hint;
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
            for (int line = 1; line <= 2; line++) tooltip.add(Component.translatable(hint + "." + line).withStyle(ChatFormatting.GRAY));
        }
    }

    private static RegistryObject<Block> reader(Nation nation) {
        return block(nation.adjective + "_card_reader", () -> new CardReaderBlock(nation));
    }

    private static RegistryObject<Block> block(String name, Supplier<Block> supplier) {
        RegistryObject<Block> block = BLOCKS.register(name, supplier);
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }
}
