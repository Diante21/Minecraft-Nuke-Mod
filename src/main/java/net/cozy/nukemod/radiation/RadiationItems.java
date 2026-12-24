package net.cozy.nukemod.radiation;

import net.cozy.nukemod.NukeMod;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import javax.annotation.Nullable;
import java.util.List;

/** RadAway, which removes rads, and Rad-X, which halves the rads you take in for a while. */
public final class RadiationItems {

    // --- Tune these to taste ---
    private static final float RADAWAY_CURE = 200;
    private static final int RAD_X_SECONDS = 180;

    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, NukeMod.MOD_ID);
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, NukeMod.MOD_ID);

    public static final RegistryObject<MobEffect> RAD_RESISTANCE = EFFECTS.register("rad_resistance",
            () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0xE8A23A) {
            });

    /** Given by hits from radioactive weapons. */
    public static final RegistryObject<MobEffect> IRRADIATED = EFFECTS.register("irradiated",
            RadioactiveWeapons.IrradiatedEffect::new);

    public static final RegistryObject<Item> RADAWAY = ITEMS.register("radaway",
            () -> new Medicine(new Item.Properties().stacksTo(16), UseAnim.DRINK, 32) {
                @Override
                void apply(ServerPlayer player) {
                    Radiation.addDose(player, -RADAWAY_CURE);
                }

                @Override
                ItemStack leftover() {
                    return new ItemStack(Items.GLASS_BOTTLE);
                }
            });

    public static final RegistryObject<Item> RAD_X = ITEMS.register("rad_x",
            () -> new Medicine(new Item.Properties().stacksTo(16), UseAnim.EAT, 16) {
                @Override
                void apply(ServerPlayer player) {
                    player.addEffect(new MobEffectInstance(RAD_RESISTANCE.get(), RAD_X_SECONDS * 20));
                }
            });

    private RadiationItems() {
    }

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
        EFFECTS.register(eventBus);
    }

    /** Taken like food or a drink, even when you aren't hungry. */
    private abstract static class Medicine extends Item {
        private final UseAnim animation;
        private final int useTicks;

        Medicine(Properties properties, UseAnim animation, int useTicks) {
            super(properties);
            this.animation = animation;
            this.useTicks = useTicks;
        }

        abstract void apply(ServerPlayer player);

        ItemStack leftover() {
            return ItemStack.EMPTY;
        }

        @Override
        public net.minecraft.world.InteractionResultHolder<ItemStack> use(Level level, Player player,
                                                                         net.minecraft.world.InteractionHand hand) {
            player.startUsingItem(hand);
            return net.minecraft.world.InteractionResultHolder.consume(player.getItemInHand(hand));
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
            if (entity instanceof ServerPlayer player) {
                apply(player);
                player.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(this));
            }
            if (entity instanceof Player player && player.getAbilities().instabuild) return stack;

            stack.shrink(1);
            ItemStack leftover = leftover();
            if (stack.isEmpty()) return leftover;
            if (!leftover.isEmpty() && entity instanceof Player player && !player.getInventory().add(leftover)) {
                player.drop(leftover, false);
            }
            return stack;
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) {
            return animation;
        }

        @Override
        public int getUseDuration(ItemStack stack) {
            return useTicks;
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.translatable(getDescriptionId() + ".tooltip").withStyle(ChatFormatting.GRAY));
        }
    }
}
