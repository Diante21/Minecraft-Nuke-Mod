package net.cozy.nukemod.powerarmor;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.materials.ArmorSet;
import net.cozy.nukemod.materials.WastelandArmorItem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

/**
 * One piece of a suit of power armor. The chestplate holds the power for all of it. A piece never breaks,
 * but once it is worn out it does nothing until it is repaired.
 */
public class PowerArmorItem extends WastelandArmorItem {

    static final String TEXTURE = NukeMod.MOD_ID + ":textures/entity/power_armor.png";
    private static final String ENERGY = "Energy";

    PowerArmorItem(Type type) {
        super(ArmorSet.POWER, type, new Item.Properties().rarity(Rarity.RARE).fireResistant());
    }

    static int getEnergy(ItemStack chestplate) {
        return chestplate.getTag() == null ? 0 : chestplate.getTag().getInt(ENERGY);
    }

    static void setEnergy(ItemStack chestplate, int energy) {
        chestplate.getOrCreateTag().putInt(ENERGY, Mth.clamp(energy, 0, PowerArmor.CELL));
    }

    static boolean isWornOut(ItemStack stack) {
        return stack.getDamageValue() >= stack.getMaxDamage() - 1;
    }

    @Override
    public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, T entity, Consumer<T> onBroken) {
        return Math.min(amount, Math.max(0, stack.getMaxDamage() - 1 - stack.getDamageValue()));
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        return isWornOut(stack) ? ImmutableMultimap.of() : super.getAttributeModifiers(slot, stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        if (isWornOut(stack)) tooltip.add(Component.translatable("tooltip.nukemod.power_armor.worn_out").withStyle(ChatFormatting.RED));
        if (type == Type.CHESTPLATE) {
            tooltip.add(Component.translatable("tooltip.nukemod.power_armor.energy", PowerArmor.percent(getEnergy(stack))).withStyle(ChatFormatting.AQUA));
        }
        tooltip.add(Component.translatable("tooltip.nukemod.power_armor.set").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.nukemod.power_armor.exit", Component.keybind(PowerArmor.KEY)).withStyle(ChatFormatting.GRAY));
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return TEXTURE;
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
                return PowerArmorClient.model(slot);
            }
        });
    }
}
