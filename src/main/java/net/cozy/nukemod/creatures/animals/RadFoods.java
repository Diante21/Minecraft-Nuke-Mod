package net.cozy.nukemod.creatures.animals;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.radiation.Radiation;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.food.Foods;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import javax.annotation.Nullable;
import java.util.List;

/** Food from mutant animals and plants. As filling as the clean kind, but irradiated; cooking removes most of it. */
@Mod.EventBusSubscriber(modid = NukeMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class RadFoods {

    // --- Tune these to taste ---
    private static final int RAW_RADS = 20;
    private static final int COOKED_RADS = 6;
    private static final int STEW_RADS = -40;

    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, NukeMod.MOD_ID);

    public static final RegistryObject<Item> RAD_BEEF = food("rad_beef", Foods.BEEF, RAW_RADS);
    public static final RegistryObject<Item> COOKED_RAD_BEEF = food("cooked_rad_beef", Foods.COOKED_BEEF, COOKED_RADS);
    public static final RegistryObject<Item> RAD_MUTTON = food("rad_mutton", Foods.MUTTON, RAW_RADS);
    public static final RegistryObject<Item> COOKED_RAD_MUTTON = food("cooked_rad_mutton", Foods.COOKED_MUTTON, COOKED_RADS);
    public static final RegistryObject<Item> RAD_PORK = food("rad_pork", Foods.PORKCHOP, RAW_RADS);
    public static final RegistryObject<Item> COOKED_RAD_PORK = food("cooked_rad_pork", Foods.COOKED_PORKCHOP, COOKED_RADS);
    public static final RegistryObject<Item> RAD_CHICKEN = food("rad_chicken", Foods.CHICKEN, RAW_RADS);
    public static final RegistryObject<Item> COOKED_RAD_CHICKEN = food("cooked_rad_chicken", Foods.COOKED_CHICKEN, COOKED_RADS);
    public static final RegistryObject<Item> LURKER_MEAT = food("lurker_meat", Foods.CHICKEN, RAW_RADS);
    public static final RegistryObject<Item> COOKED_LURKER_MEAT = food("cooked_lurker_meat", Foods.COOKED_BEEF, COOKED_RADS);
    public static final RegistryObject<Item> MOLE_RAT_MEAT = food("mole_rat_meat", Foods.CHICKEN, RAW_RADS);
    public static final RegistryObject<Item> COOKED_MOLE_RAT_MEAT = food("cooked_mole_rat_meat", Foods.COOKED_PORKCHOP, COOKED_RADS);
    public static final RegistryObject<Item> GATOR_MEAT = food("gator_meat", Foods.BEEF, RAW_RADS);
    public static final RegistryObject<Item> COOKED_GATOR_MEAT = food("cooked_gator_meat", Foods.COOKED_BEEF, COOKED_RADS);
    public static final RegistryObject<Item> BAKED_TATO = food("baked_tato", Foods.BAKED_POTATO, 1);
    public static final RegistryObject<Item> RAZORGRAIN_BREAD = food("razorgrain_bread", Foods.BREAD, 1);
    /** Takes rads away instead. */
    public static final RegistryObject<Item> WASTELAND_STEW = ITEMS.register("wasteland_stew", () -> new RadFoodItem(new Item.Properties()
            .stacksTo(1).craftRemainder(Items.BOWL).food(new FoodProperties.Builder().nutrition(10).saturationMod(0.7f).alwaysEat().build()), STEW_RADS) {
        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
            ItemStack rest = super.finishUsingItem(stack, level, entity);
            return entity instanceof Player player && player.getAbilities().instabuild ? rest : new ItemStack(Items.BOWL);
        }
    });
    public static final RegistryObject<Item> RAD_EGG = ITEMS.register("rad_egg",
            () -> new RadEggItem(new Item.Properties().stacksTo(16)));

    private RadFoods() {
    }

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }

    private static RegistryObject<Item> food(String name, FoodProperties food, int rads) {
        return ITEMS.register(name, () -> new RadFoodItem(new Item.Properties().food(food), rads));
    }

    /** Adds the rads of something eaten, or takes them away if negative. */
    public static void irradiate(LivingEntity eater, int rads) {
        if (!(eater instanceof ServerPlayer player)) return;
        if (rads < 0) Radiation.addDose(player, rads);
        else Radiation.expose(player, rads);
    }

    public static Component tooltip(int rads) {
        return Component.translatable("tooltip.nukemod.rads", rads < 0 ? rads : "+" + rads).withStyle(rads < 0 ? ChatFormatting.AQUA : ChatFormatting.GREEN);
    }

    @SubscribeEvent
    public static void onCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) ITEMS.getEntries().forEach(event::accept);
    }

    private static class RadFoodItem extends Item {
        private final int rads;

        RadFoodItem(Properties properties, int rads) {
            super(properties);
            this.rads = rads;
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
            irradiate(entity, rads);
            return super.finishUsingItem(stack, level, entity);
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(RadFoods.tooltip(rads));
        }
    }

    private static class RadEggItem extends Item {
        RadEggItem(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.EGG_THROW, SoundSource.PLAYERS,
                    0.5f, 0.4f / (level.getRandom().nextFloat() * 0.4f + 0.8f));
            if (!level.isClientSide) {
                ThrownRadEgg egg = new ThrownRadEgg(level, player);
                egg.setItem(stack);
                egg.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, 1.5f, 1);
                level.addFreshEntity(egg);
            }
            player.awardStat(Stats.ITEM_USED.get(this));
            if (!player.getAbilities().instabuild) stack.shrink(1);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
    }
}
