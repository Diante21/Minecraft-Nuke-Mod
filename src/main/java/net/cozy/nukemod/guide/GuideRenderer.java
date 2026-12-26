package net.cozy.nukemod.guide;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.creatures.CreatureTypes;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Shaped like a player. His face is a picture of its own, a square PNG of any size: guide_face.png. */
@Mod.EventBusSubscriber(modid = NukeMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class GuideRenderer extends HumanoidMobRenderer<WastelandGuide, PlayerModel<WastelandGuide>> {

    private static final ResourceLocation SKIN = new ResourceLocation(NukeMod.MOD_ID, "textures/entity/guide.png");
    private static final ResourceLocation FACE = new ResourceLocation(NukeMod.MOD_ID, "textures/entity/guide_face.png");

    private GuideRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
        model.hat.visible = false; // it would cover the face
        addLayer(new FaceLayer(this));
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(CreatureTypes.GUIDE.get(), GuideRenderer::new);
    }

    @Override
    public ResourceLocation getTextureLocation(WastelandGuide guide) {
        return SKIN;
    }

    private static class FaceLayer extends RenderLayer<WastelandGuide, PlayerModel<WastelandGuide>> {
        FaceLayer(RenderLayerParent<WastelandGuide, PlayerModel<WastelandGuide>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, WastelandGuide guide, float limbSwing,
                           float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
            pose.pushPose();
            getParentModel().head.translateAndRotate(pose);
            VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(FACE));
            corner(pose, buffer, light, 0.25f, -0.5f, 1, 0);
            corner(pose, buffer, light, -0.25f, -0.5f, 0, 0);
            corner(pose, buffer, light, -0.25f, 0, 0, 1);
            corner(pose, buffer, light, 0.25f, 0, 1, 1);
            pose.popPose();
        }

        // Just in front of the head
        private static void corner(PoseStack pose, VertexConsumer buffer, int light, float x, float y, float u, float v) {
            buffer.vertex(pose.last().pose(), x, y, -0.253f).color(255, 255, 255, 255).uv(u, v)
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(pose.last().normal(), 0, 0, -1).endVertex();
        }
    }
}
