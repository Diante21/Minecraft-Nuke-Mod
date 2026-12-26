package net.cozy.nukemod.launch;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Puts the missile together out of stretched blocks. */
final class MissileRenderer extends EntityRenderer<NuclearMissile> {

    private final BlockRenderDispatcher blocks;

    MissileRenderer(EntityRendererProvider.Context context) {
        super(context);
        blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(NuclearMissile missile, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        if (missile.isFalling()) { // nose down
            pose.translate(0, 7, 0);
            pose.mulPose(Axis.XP.rotationDegrees(180));
        }
        box(pose, buffers, Blocks.WHITE_CONCRETE, 1.3f, 0.6f, 2.6f, 1.3f);
        box(pose, buffers, Blocks.BLACK_CONCRETE, 1.32f, 3.2f, 0.4f, 1.32f);
        box(pose, buffers, Blocks.WHITE_CONCRETE, 1.3f, 3.6f, 1.6f, 1.3f);
        box(pose, buffers, Blocks.RED_CONCRETE, 1, 5.2f, 0.7f, 1);
        box(pose, buffers, Blocks.RED_CONCRETE, 0.6f, 5.9f, 0.6f, 0.6f);
        box(pose, buffers, Blocks.RED_CONCRETE, 0.25f, 6.5f, 0.5f, 0.25f);
        box(pose, buffers, Blocks.GRAY_CONCRETE, 0.8f, 0, 0.6f, 0.8f);
        box(pose, buffers, Blocks.RED_CONCRETE, 2.9f, 0.3f, 1.5f, 0.2f);
        box(pose, buffers, Blocks.RED_CONCRETE, 0.2f, 0.3f, 1.5f, 2.9f);
        pose.popPose();
        super.render(missile, yaw, partialTick, pose, buffers, light);
    }

    private void box(PoseStack pose, MultiBufferSource buffers, Block block, float width, float y, float height, float depth) {
        pose.pushPose();
        pose.translate(-width / 2, y, -depth / 2);
        pose.scale(width, height, depth);
        blocks.renderSingleBlock(block.defaultBlockState(), pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    @SuppressWarnings("deprecation")
    @Override
    public ResourceLocation getTextureLocation(NuclearMissile missile) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
