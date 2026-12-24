package net.cozy.nukemod.settlers;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.creatures.CreatureTypes;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Survivors are shaped like players. What they wear shows their job. */
@Mod.EventBusSubscriber(modid = NukeMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class SurvivorRenderer extends HumanoidMobRenderer<Survivor, SurvivorRenderer.Model> {

    private SurvivorRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(context.bakeLayer(ModelLayers.PLAYER)), 0.5f);
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(CreatureTypes.SURVIVOR.get(), SurvivorRenderer::new);
    }

    @Override
    public ResourceLocation getTextureLocation(Survivor survivor) {
        String name = survivor.getRole().key();
        if (survivor.getRole() == Survivor.Role.SETTLER) name += "_" + (Math.floorMod(survivor.getVariant(), Survivor.VARIANTS) + 1);
        return new ResourceLocation(NukeMod.MOD_ID, "textures/entity/survivor_" + name + ".png");
    }

    static class Model extends PlayerModel<Survivor> {
        Model(ModelPart root) {
            super(root, false);
        }

        @Override
        public void prepareMobModel(Survivor survivor, float limbSwing, float limbSwingAmount, float partialTick) {
            rightArmPose = HumanoidModel.ArmPose.EMPTY;
            leftArmPose = HumanoidModel.ArmPose.EMPTY;
            HumanoidModel.ArmPose pose = survivor.getMainHandItem().isEmpty() ? HumanoidModel.ArmPose.EMPTY
                    : survivor.isAggressive() ? HumanoidModel.ArmPose.BOW_AND_ARROW : HumanoidModel.ArmPose.ITEM;
            if (survivor.getMainArm() == HumanoidArm.RIGHT) rightArmPose = pose;
            else leftArmPose = pose;
            super.prepareMobModel(survivor, limbSwing, limbSwingAmount, partialTick);
        }
    }
}
