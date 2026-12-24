package net.cozy.nukemod.wasteland.plants;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.creatures.animals.RadFoods;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.HugeMushroomBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.cozy.nukemod.radiation.Radiation;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Supplier;

/** Plants that learned to live here: glowing mushrooms, and crops that grow in dead soil. */
public final class WastelandPlants {

    // --- Tune these to taste ---
    private static final int MUSHROOM_RADS = 8, TATO_RADS = 4, MUTFRUIT_RADS = 2;
    private static final int NIGHT_VISION_SECONDS = 30;
    private static final int RADIATION_REACH = 3; // how close radioactive blocks must be to speed up growth

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, NukeMod.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, NukeMod.MOD_ID);

    public static final ResourceKey<DamageType> RAZORGRAIN_CUT =
            ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(NukeMod.MOD_ID, "razorgrain"));

    public static final RegistryObject<Block> GLOWING_MUSHROOM = BLOCKS.register("glowing_mushroom", () -> new GlowingMushroomBlock(
            plant(MapColor.COLOR_CYAN, SoundType.GRASS).lightLevel(state -> 7).emissiveRendering((state, level, pos) -> true)));
    public static final RegistryObject<Block> MUSHROOM_CAP = BLOCKS.register("glowing_mushroom_cap", () -> new HugeMushroomBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(0.2f).sound(SoundType.WOOD)
                    .lightLevel(state -> 13).emissiveRendering((state, level, pos) -> true)));
    public static final RegistryObject<Block> MUSHROOM_STEM = BLOCKS.register("glowing_mushroom_stem", () -> new HugeMushroomBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_LIGHT_BLUE).strength(0.2f).sound(SoundType.WOOD)));

    public static final RegistryObject<Block> RAZORGRAIN_CROP = BLOCKS.register("razorgrain",
            () -> new RazorgrainBlock(plant(MapColor.COLOR_ORANGE, SoundType.CROP)));
    public static final RegistryObject<Block> TATO_CROP = BLOCKS.register("tatos",
            () -> new MutatedCropBlock(plant(MapColor.PLANT, SoundType.CROP), () -> WastelandPlants.TATO.get()));
    public static final RegistryObject<Block> MUTFRUIT_BUSH = BLOCKS.register("mutfruit_bush",
            () -> new MutfruitBushBlock(plant(MapColor.PLANT, SoundType.SWEET_BERRY_BUSH)));

    public static final RegistryObject<Item> MUSHROOM = edible("glowing_mushroom", GLOWING_MUSHROOM, new FoodProperties.Builder()
            .nutrition(2).saturationMod(0.3f).alwaysEat()
            .effect(() -> new MobEffectInstance(MobEffects.NIGHT_VISION, NIGHT_VISION_SECONDS * 20), 1).build(), MUSHROOM_RADS);
    public static final RegistryObject<Item> TATO = edible("tato", TATO_CROP,
            new FoodProperties.Builder().nutrition(2).saturationMod(0.3f).build(), TATO_RADS);
    public static final RegistryObject<Item> MUTFRUIT = edible("mutfruit", MUTFRUIT_BUSH,
            new FoodProperties.Builder().nutrition(3).saturationMod(0.4f).build(), MUTFRUIT_RADS);
    public static final RegistryObject<Item> RAZORGRAIN_SEEDS = ITEMS.register("razorgrain_seeds",
            () -> new ItemNameBlockItem(RAZORGRAIN_CROP.get(), new Item.Properties()));
    public static final RegistryObject<Item> RAZORGRAIN = ITEMS.register("razorgrain", () -> new Item(new Item.Properties()));

    static {
        for (RegistryObject<Block> block : List.of(MUSHROOM_CAP, MUSHROOM_STEM)) {
            ITEMS.register(block.getId().getPath(), () -> new BlockItem(block.get(), new Item.Properties()));
        }
    }

    private WastelandPlants() {
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
        ITEMS.register(eventBus);
        eventBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) ITEMS.getEntries().forEach(event::accept);
        });
        eventBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(WastelandPlants::makeCompostable));
    }

    private static void makeCompostable() {
        ComposterBlock.COMPOSTABLES.put(RAZORGRAIN_SEEDS.get(), 0.3f);
        ComposterBlock.COMPOSTABLES.put(MUTFRUIT.get(), 0.5f);
        for (RegistryObject<Item> item : List.of(MUSHROOM, TATO, RAZORGRAIN)) ComposterBlock.COMPOSTABLES.put(item.get(), 0.65f);
        ComposterBlock.COMPOSTABLES.put(MUSHROOM_CAP.get().asItem(), 0.85f);
        ComposterBlock.COMPOSTABLES.put(MUSHROOM_STEM.get().asItem(), 0.65f);
    }

    private static BlockBehaviour.Properties plant(MapColor color, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(color).noCollission().randomTicks().instabreak().sound(sound)
                .pushReaction(PushReaction.DESTROY);
    }

    private static RegistryObject<Item> edible(String name, Supplier<Block> block, FoodProperties food, int rads) {
        return ITEMS.register(name, () -> new PlantFoodItem(block.get(), new Item.Properties().food(food), rads));
    }

    /** Mutated crops grow twice as fast next to something radioactive. */
    static boolean isIrradiated(Level level, BlockPos pos) {
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-RADIATION_REACH, -1, -RADIATION_REACH), pos.offset(RADIATION_REACH, 1, RADIATION_REACH))) {
            BlockState state = level.getBlockState(near);
            if (!state.isAir() && Radiation.isRadioactive(state)) return true;
        }
        return false;
    }

    /** Planted or eaten, like a carrot. */
    private static class PlantFoodItem extends ItemNameBlockItem {
        private final int rads;

        PlantFoodItem(Block block, Properties properties, int rads) {
            super(block, properties);
            this.rads = rads;
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
            RadFoods.irradiate(entity, rads);
            return super.finishUsingItem(stack, level, entity);
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(RadFoods.tooltip(rads));
        }
    }
}
