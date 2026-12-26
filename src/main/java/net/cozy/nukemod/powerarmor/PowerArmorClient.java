package net.cozy.nukemod.powerarmor;

import com.mojang.blaze3d.platform.InputConstants;
import net.cozy.nukemod.NukeMod;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderArmEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.Map;

/** How power armor looks on a player, its key and its line below the radiation meter. */
@Mod.EventBusSubscriber(modid = NukeMod.MOD_ID, value = Dist.CLIENT)
public final class PowerArmorClient {

    private static final float SIZE = 1.15f; // of a player in a suit

    private static final KeyMapping CLIMB_OUT = new KeyMapping(PowerArmor.KEY, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, KeyMapping.CATEGORY_GAMEPLAY);
    private static final Map<EquipmentSlot, PowerArmorModel> MODELS = new EnumMap<>(EquipmentSlot.class);

    private PowerArmorClient() {
    }

    static PowerArmorModel model(EquipmentSlot slot) {
        return MODELS.get(slot);
    }

    /** The line that shows how much power is left, or null without a suit. */
    @Nullable
    public static Component status(Player player) {
        ItemStack chestplate = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!(chestplate.getItem() instanceof PowerArmorItem)) return null;
        if (!PowerArmor.isComplete(player)) return Component.translatable("hud.nukemod.power_armor.incomplete").withStyle(ChatFormatting.RED);
        int energy = PowerArmorItem.getEnergy(chestplate), cells = PowerArmor.countCells(player);
        if (energy <= 0) return Component.translatable("hud.nukemod.power_armor.empty").withStyle(ChatFormatting.RED);
        return Component.translatable("hud.nukemod.power_armor", PowerArmor.percent(energy), cells)
                .withStyle(cells == 0 && energy < PowerArmor.CELL / 4 ? ChatFormatting.GOLD : ChatFormatting.AQUA);
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        while (CLIMB_OUT.consumeClick()) {
            if (Minecraft.getInstance().player != null) PowerArmorNetwork.climbOut();
        }
    }

    private static boolean isInSuit(Player player) {
        return player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof PowerArmorItem
                && player.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof PowerArmorItem;
    }

    // Last, so that nothing can cancel it after this
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void beforePlayer(RenderPlayerEvent.Pre event) {
        event.getPoseStack().pushPose();
        if (isInSuit(event.getEntity())) event.getPoseStack().scale(SIZE, SIZE, SIZE);
    }

    @SubscribeEvent
    public static void afterPlayer(RenderPlayerEvent.Post event) {
        event.getPoseStack().popPose();
    }

    // The arm in first person
    @SubscribeEvent
    public static void onRenderArm(RenderArmEvent event) {
        if (!(event.getPlayer().getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof PowerArmorItem)) return;
        PowerArmorModel model = model(EquipmentSlot.CHEST);
        ModelPart arm = event.getArm() == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        arm.resetPose();
        arm.visible = true;
        arm.render(event.getPoseStack(), event.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(new ResourceLocation(PowerArmorItem.TEXTURE))),
                event.getPackedLight(), OverlayTexture.NO_OVERLAY);
        event.setCanceled(true);
    }

    @Mod.EventBusSubscriber(modid = NukeMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static final class Registration {
        @SubscribeEvent
        public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
            event.register(CLIMB_OUT);
        }

        @SubscribeEvent
        public static void onRegisterLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
            for (EquipmentSlot slot : PowerArmorSuit.SLOTS) event.registerLayerDefinition(PowerArmorModel.layer(slot), () -> PowerArmorModel.create(slot));
            event.registerLayerDefinition(PowerArmorModel.FRAME, PowerArmorModel::createFrame);
        }

        @SubscribeEvent
        public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(PowerArmorItems.SUIT.get(), PowerArmorSuitRenderer::new);
        }

        // Also when resource packs are reloaded
        @SubscribeEvent
        public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
            EntityModelSet models = event.getEntityModels();
            for (EquipmentSlot slot : PowerArmorSuit.SLOTS) MODELS.put(slot, new PowerArmorModel(models.bakeLayer(PowerArmorModel.layer(slot))));
        }
    }
}
