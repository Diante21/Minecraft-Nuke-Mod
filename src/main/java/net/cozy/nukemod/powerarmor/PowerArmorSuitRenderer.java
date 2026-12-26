package net.cozy.nukemod.powerarmor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.cozy.nukemod.NukeMod;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;

/** A suit with nobody in it, so its frame shows where pieces are missing. */
final class PowerArmorSuitRenderer extends EntityRenderer<PowerArmorSuit> {

    private static final float SIZE = 1.08f; // the same as a player's in a suit
    private static final ResourceLocation INTACT = new ResourceLocation(PowerArmorItem.TEXTURE);
    private static final ResourceLocation WRECKED = new ResourceLocation(NukeMod.MOD_ID, "textures/entity/power_armor_wrecked.png");

    private final PowerArmorModel frame;

    PowerArmorSuitRenderer(EntityRendererProvider.Context context) {
        super(context);
        frame = new PowerArmorModel(context.bakeLayer(PowerArmorModel.FRAME));
        shadowRadius = 0.6f;
    }

    @Override
    public void render(PowerArmorSuit suit, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180 - suit.getYRot()));
        pose.scale(-SIZE, -SIZE, SIZE);
        pose.translate(0, -1.501f, 0);
        draw(frame, suit, pose, buffers, light);
        for (EquipmentSlot slot : PowerArmorSuit.SLOTS) {
            if (!suit.getPiece(slot).isEmpty()) draw(PowerArmorClient.model(slot), suit, pose, buffers, light);
        }
        pose.popPose();
        super.render(suit, yaw, partialTick, pose, buffers, light);
    }

    private void draw(PowerArmorModel model, PowerArmorSuit suit, PoseStack pose, MultiBufferSource buffers, int light) {
        model.stand(suit.isWrecked());
        model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(suit))), light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
    }

    @Override
    public ResourceLocation getTextureLocation(PowerArmorSuit suit) {
        return suit.isWrecked() ? WRECKED : INTACT;
    }
}
