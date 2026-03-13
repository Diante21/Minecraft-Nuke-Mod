package net.cozy.nukemod.block;
import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.block.custom.RadioactiveBlock;
import net.cozy.nukemod.item.UraniumItems;

import net.minecraft.network.chat.Component;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;
import java.util.function.Supplier;

public class UraniumBlocks {


    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, NukeMod.MOD_ID);


    public static final RegistryObject<Block> URANIUM_ORE = registerBlock("uranium_ore",
            () -> new DropExperienceBlock(BlockBehaviour.Properties.of()
                                .strength(15f)
                                .requiresCorrectToolForDrops()
                                .sound(SoundType.METAL), UniformInt.of(2,5)));


    public static final RegistryObject<Block> URANIUM_DEEPSLATE_ORE = registerBlock("uranium_deepslate_ore",
            () -> new DropExperienceBlock(BlockBehaviour.Properties.of()
                    .strength(20f)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.DEEPSLATE), UniformInt.of(4,7)));



    public static final RegistryObject<Block> URANIUM_BLOCK = registerBlock("uranium_block",
            () -> new Block(BlockBehaviour.Properties.of()
                    .strength(10f)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)));

    public static final RegistryObject<Block> URANIUM_BRICK_BLOCK = registerBlock("uranium_brick_block",
            () -> new Block(BlockBehaviour.Properties.of()
                    .strength(10f)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)));

    public static final RegistryObject<Block> RADIOACTIVE_URANIUM_ORE = registerBlock("radioactive_uranium_ore",
            () -> new RadioactiveBlock(BlockBehaviour.Properties.of()
                    .strength(10f)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)));
/*


    // This map allows us to easily retrieve the radioactive block instance by its name, which is useful for the tooltip logic in the BlockItem registration.
    private static Map<String, Block> radioactiveBlocks = Map.of(
              "radioactive_uranium_block", RADIOACTIVE_URANIUM_BLOCK.get()
    );

    // Helper method to get the radioactive block instance by name, which is used in the tooltip logic for the BlockItem registration.
    Map.Entry<String, Block> getRadioactiveBlockEntry(String name) {
        return radioactiveBlocks.entrySet().stream()
                .filter(entry -> entry.getKey().equals(name))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No radioactive block found with name: " + name));
    }
*/

    /**
     * Helper method to register a block and its corresponding BlockItem so that it shows up in the creative inventory
     * @param name
     * @param block
     * @return
     * @param <T>
     */
    private static <T extends Block> RegistryObject<T> registerBlock(String name, Supplier<T> block){
        RegistryObject<T> toReturn = BLOCKS.register(name, block);

        // Only the radioactive uranium block gets a special BlockItem tooltip.
        if ("radioactive_uranium_block".equals(name)) {
            registerRadioactiveBlockItem(name, toReturn);
        } else {
            registerBlockItem(name, toReturn);
        }

        return toReturn;
    }

    /**
     * Default BlockItem registration (no special tooltip).
     */
    private static <T extends Block> void registerBlockItem(String name, RegistryObject<T> block){
        UraniumItems.ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
    }

    /**
     * BlockItem registration for the radioactive uranium block with a tooltip.
     */
    private static <T extends Block> void registerRadioactiveBlockItem(String name, RegistryObject<T> block){
        UraniumItems.ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()) {
            @Override
            public void appendHoverText(ItemStack stack, Level level, List<Component> tooltips, TooltipFlag flag) {
                tooltips.add(Component.translatable("tooltip.nukemod.radioactive_uranium_block"));
            }
        });
    }


    public static void register(IEventBus eventBus)
    {
        BLOCKS.register(eventBus);
    }
}
