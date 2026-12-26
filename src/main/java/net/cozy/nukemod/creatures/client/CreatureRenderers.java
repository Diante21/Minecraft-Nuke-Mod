package net.cozy.nukemod.creatures.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.creatures.BogLurkerEntity;
import net.cozy.nukemod.creatures.CraneEntity;
import net.cozy.nukemod.creatures.CreatureTypes;
import net.cozy.nukemod.creatures.DreadclawEntity;
import net.cozy.nukemod.creatures.GlassScorpionEntity;
import net.cozy.nukemod.creatures.MoleRatEntity;
import net.cozy.nukemod.creatures.MutantHoundEntity;
import net.cozy.nukemod.creatures.RadroachEntity;
import net.cozy.nukemod.creatures.SentryBotEntity;
import net.cozy.nukemod.creatures.SewerGatorEntity;
import net.cozy.nukemod.creatures.SuperMutantEntity;
import net.cozy.nukemod.creatures.WastelandRaider;
import net.cozy.nukemod.labs.Nation;
import net.cozy.nukemod.nn.zombies.GhoulModel;
import net.cozy.nukemod.nn.zombies.GhoulRenderer;
import net.cozy.nukemod.nn.zombies.SmartZombieEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.SilverfishModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.AbstractZombieRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;

/** How the wasteland creatures look. */
@Mod.EventBusSubscriber(modid = NukeMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class CreatureRenderers {

    private CreatureRenderers() {
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation(NukeMod.MOD_ID, "textures/entity/" + name + ".png");
    }

    private static <T extends net.minecraft.world.entity.LivingEntity, M extends net.minecraft.client.model.EntityModel<T>>
    EyesLayer<T, M> glow(net.minecraft.client.renderer.entity.RenderLayerParent<T, M> parent, String name) {
        RenderType type = RenderType.eyes(texture(name));
        return new EyesLayer<>(parent) {
            @Override
            public RenderType renderType() {
                return type;
            }
        };
    }

    @SubscribeEvent
    public static void onRegisterLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(HoundModel.LAYER, HoundModel::createLayer);
        event.registerLayerDefinition(ScorpionModel.LAYER, ScorpionModel::createLayer);
        event.registerLayerDefinition(LurkerModel.LAYER, LurkerModel::createLayer);
        event.registerLayerDefinition(MoleRatModel.LAYER, MoleRatModel::createLayer);
        event.registerLayerDefinition(DreadclawModel.LAYER, DreadclawModel::createLayer);
        event.registerLayerDefinition(GatorModel.LAYER, GatorModel::createLayer);
        event.registerLayerDefinition(SentryBotModel.LAYER, SentryBotModel::createLayer);
        event.registerLayerDefinition(CraneModel.LAYER, CraneModel::createLayer);
        event.registerLayerDefinition(SuperMutantModel.LAYER, SuperMutantModel::createLayer);
        event.registerLayerDefinition(SuperMutantModel.BOMBER_LAYER, SuperMutantModel::createBomberLayer);
        event.registerLayerDefinition(SuperMutantModel.BEHEMOTH_LAYER, SuperMutantModel::createBehemothLayer);
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(CreatureTypes.RADROACH.get(), RadroachRenderer::new);
        event.registerEntityRenderer(CreatureTypes.MUTANT_HOUND.get(), HoundRenderer::new);
        event.registerEntityRenderer(CreatureTypes.GLOWING_ONE.get(), GlowingOneRenderer::new);
        event.registerEntityRenderer(CreatureTypes.RAIDER.get(), RaiderRenderer::new);
        event.registerEntityRenderer(CreatureTypes.GLASS_SCORPION.get(), ScorpionRenderer::new);
        event.registerEntityRenderer(CreatureTypes.BOG_LURKER.get(), LurkerRenderer::new);
        event.registerEntityRenderer(CreatureTypes.CINDER_GHOUL.get(), CinderGhoulRenderer::new);
        event.registerEntityRenderer(CreatureTypes.MOLE_RAT.get(), MoleRatRenderer::new);
        event.registerEntityRenderer(CreatureTypes.CAVE_GHOUL.get(), CaveGhoulRenderer::new);
        event.registerEntityRenderer(CreatureTypes.DREADCLAW.get(), DreadclawRenderer::new);
        event.registerEntityRenderer(CreatureTypes.SEWER_GATOR.get(), GatorRenderer::new);
        event.registerEntityRenderer(CreatureTypes.SENTRY_BOT.get(), SentryBotRenderer::new);
        event.registerEntityRenderer(CreatureTypes.CRANE.get(), CraneRenderer::new);
        event.registerEntityRenderer(CreatureTypes.SUPER_MUTANT.get(),
                context -> new SuperMutantRenderer<>(context, SuperMutantModel.LAYER, "super_mutant", 1.25f));
        event.registerEntityRenderer(CreatureTypes.MUTANT_BOMBER.get(),
                context -> new SuperMutantRenderer<>(context, SuperMutantModel.BOMBER_LAYER, "mutant_bomber", 1.2f));
        event.registerEntityRenderer(CreatureTypes.MUTANT_BEHEMOTH.get(),
                context -> new SuperMutantRenderer<>(context, SuperMutantModel.BEHEMOTH_LAYER, "mutant_behemoth", 2.4f));
    }

    static class RadroachRenderer extends MobRenderer<RadroachEntity, SilverfishModel<RadroachEntity>> {
        RadroachRenderer(EntityRendererProvider.Context context) {
            super(context, new SilverfishModel<>(context.bakeLayer(ModelLayers.SILVERFISH)), 0.35f);
        }

        @Override
        protected void scale(RadroachEntity entity, PoseStack pose, float partialTick) {
            pose.scale(1.4f, 1.1f, 1.5f);
        }

        @Override
        protected float getFlipDegrees(RadroachEntity entity) {
            return 180;
        }

        @Override
        public ResourceLocation getTextureLocation(RadroachEntity entity) {
            return texture("radroach");
        }
    }

    static class HoundRenderer extends MobRenderer<MutantHoundEntity, HoundModel> {
        HoundRenderer(EntityRendererProvider.Context context) {
            super(context, new HoundModel(context.bakeLayer(HoundModel.LAYER)), 0.5f);
            addLayer(glow(this, "mutant_hound_eyes"));
        }

        @Override
        protected void scale(MutantHoundEntity entity, PoseStack pose, float partialTick) {
            pose.scale(1.15f, 1.15f, 1.15f);
        }

        @Override
        public ResourceLocation getTextureLocation(MutantHoundEntity entity) {
            return texture("mutant_hound");
        }
    }

    static class GlowingOneRenderer extends GhoulRenderer {
        GlowingOneRenderer(EntityRendererProvider.Context context) {
            super(context);
            addLayer(glow(this, "glowing_one_glow"));
        }

        @Override
        protected void scale(net.cozy.nukemod.nn.zombies.SmartZombieEntity entity, PoseStack pose, float partialTick) {
            pose.scale(1.08f, 1.08f, 1.08f);
        }

        @Override
        public ResourceLocation getTextureLocation(Zombie entity) {
            return texture("glowing_one");
        }
    }

    static class ScorpionRenderer extends MobRenderer<GlassScorpionEntity, ScorpionModel> {
        ScorpionRenderer(EntityRendererProvider.Context context) {
            super(context, new ScorpionModel(context.bakeLayer(ScorpionModel.LAYER)), 0.7f);
            addLayer(glow(this, "glass_scorpion_glow"));
        }

        @Override
        protected void scale(GlassScorpionEntity entity, PoseStack pose, float partialTick) {
            pose.scale(1.25f, 1.25f, 1.25f);
        }

        @Override
        protected float getFlipDegrees(GlassScorpionEntity entity) {
            return 180;
        }

        @Override
        public ResourceLocation getTextureLocation(GlassScorpionEntity entity) {
            return texture("glass_scorpion");
        }
    }

    static class LurkerRenderer extends MobRenderer<BogLurkerEntity, LurkerModel> {
        LurkerRenderer(EntityRendererProvider.Context context) {
            super(context, new LurkerModel(context.bakeLayer(LurkerModel.LAYER)), 0.8f);
            addLayer(glow(this, "bog_lurker_glow"));
        }

        @Override
        protected void scale(BogLurkerEntity entity, PoseStack pose, float partialTick) {
            pose.scale(1.1f, 1.1f, 1.1f);
        }

        @Override
        protected float getFlipDegrees(BogLurkerEntity entity) {
            return 180;
        }

        @Override
        public ResourceLocation getTextureLocation(BogLurkerEntity entity) {
            return texture("bog_lurker");
        }
    }

    static class CinderGhoulRenderer extends GhoulRenderer {
        CinderGhoulRenderer(EntityRendererProvider.Context context) {
            super(context);
            addLayer(glow(this, "cinder_ghoul_glow"));
        }

        @Override
        public ResourceLocation getTextureLocation(Zombie entity) {
            return texture("cinder_ghoul");
        }
    }

    static class MoleRatRenderer extends MobRenderer<MoleRatEntity, MoleRatModel> {
        MoleRatRenderer(EntityRendererProvider.Context context) {
            super(context, new MoleRatModel(context.bakeLayer(MoleRatModel.LAYER)), 0.45f);
        }

        @Override
        protected void scale(MoleRatEntity entity, PoseStack pose, float partialTick) {
            pose.scale(1.15f, 1.15f, 1.15f);
            float depth = entity.getDepth(partialTick);
            pose.translate(0, depth * 1.2f, 0); // down: the model is upside down here
            pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(depth > 0 && entity.isDigging() ? 35 * depth : -35 * depth));
        }

        @Override
        public ResourceLocation getTextureLocation(MoleRatEntity entity) {
            return texture("mole_rat");
        }
    }

    static class DreadclawRenderer extends MobRenderer<DreadclawEntity, DreadclawModel> {
        DreadclawRenderer(EntityRendererProvider.Context context) {
            super(context, new DreadclawModel(context.bakeLayer(DreadclawModel.LAYER)), 0.9f);
            addLayer(glow(this, "dreadclaw_eyes"));
        }

        @Override
        protected void scale(DreadclawEntity entity, PoseStack pose, float partialTick) {
            pose.scale(1.2f, 1.2f, 1.2f);
        }

        @Override
        public ResourceLocation getTextureLocation(DreadclawEntity entity) {
            return texture("dreadclaw");
        }
    }

    static class GatorRenderer extends MobRenderer<SewerGatorEntity, GatorModel> {
        GatorRenderer(EntityRendererProvider.Context context) {
            super(context, new GatorModel(context.bakeLayer(GatorModel.LAYER)), 0.8f);
            addLayer(glow(this, "sewer_gator_eyes"));
        }

        @Override
        protected void scale(SewerGatorEntity entity, PoseStack pose, float partialTick) {
            pose.scale(entity.getSize(), entity.getSize(), entity.getSize());
        }

        @Override
        public ResourceLocation getTextureLocation(SewerGatorEntity entity) {
            return texture("sewer_gator");
        }
    }

    static class SentryBotRenderer extends MobRenderer<SentryBotEntity, SentryBotModel> {
        SentryBotRenderer(EntityRendererProvider.Context context) {
            super(context, new SentryBotModel(context.bakeLayer(SentryBotModel.LAYER)), 0.6f);
            Map<Nation, RenderType> eyes = Map.of(Nation.AURELIA, RenderType.eyes(texture("sentry_bot_aurelia_eyes")),
                    Nation.KORVATH, RenderType.eyes(texture("sentry_bot_korvath_eyes")),
                    Nation.CRANEWELL, RenderType.eyes(texture("sentry_bot_cranewell_eyes")));
            addLayer(new RenderLayer<>(this) {
                @Override
                public void render(PoseStack pose, MultiBufferSource buffers, int light, SentryBotEntity entity, float limbSwing,
                                   float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
                    getParentModel().renderToBuffer(pose, buffers.getBuffer(eyes.get(entity.getNation())), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
                }
            });
        }

        @Override
        protected void scale(SentryBotEntity entity, PoseStack pose, float partialTick) {
            pose.scale(1.25f, 1.25f, 1.25f);
        }

        @Override
        public ResourceLocation getTextureLocation(SentryBotEntity entity) {
            return texture("sentry_bot_" + entity.getNation().id());
        }
    }

    static class CraneRenderer extends MobRenderer<CraneEntity, CraneModel> {
        CraneRenderer(EntityRendererProvider.Context context) {
            super(context, new CraneModel(context.bakeLayer(CraneModel.LAYER)), 0.9f);
        }

        @Override
        public ResourceLocation getTextureLocation(CraneEntity entity) {
            return texture("silas_crane");
        }
    }

    static class CaveGhoulRenderer extends AbstractZombieRenderer<SmartZombieEntity, GhoulModel> {
        CaveGhoulRenderer(EntityRendererProvider.Context context) {
            super(context, new GhoulModel(context.bakeLayer(GhoulModel.LAYER)),
                    new GhoulModel(context.bakeLayer(ModelLayers.ZOMBIE_INNER_ARMOR)),
                    new GhoulModel(context.bakeLayer(ModelLayers.ZOMBIE_OUTER_ARMOR)));
        }

        @Override
        public ResourceLocation getTextureLocation(Zombie entity) {
            return texture("cave_ghoul");
        }
    }

    /** All super mutants, with their own size, shape and skin. */
    static class SuperMutantRenderer<T extends SuperMutantEntity> extends MobRenderer<T, SuperMutantModel<T>> {
        private final ResourceLocation skin;
        private final float size;

        SuperMutantRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer, String skin, float size) {
            super(context, new SuperMutantModel<>(context.bakeLayer(layer)), 0.6f * size);
            this.skin = texture(skin);
            this.size = size;
            addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
        }

        @Override
        protected void scale(T entity, PoseStack pose, float partialTick) {
            pose.scale(size, size, size);
        }

        @Override
        public ResourceLocation getTextureLocation(T entity) {
            return skin;
        }
    }

    static class RaiderRenderer extends HumanoidMobRenderer<WastelandRaider, RaiderModel> {
        RaiderRenderer(EntityRendererProvider.Context context) {
            super(context, new RaiderModel(context.bakeLayer(ModelLayers.PLAYER)), 0.5f);
            addLayer(new HumanoidArmorLayer<>(this,
                    new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                    new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),
                    context.getModelManager()));
        }

        @Override
        public ResourceLocation getTextureLocation(WastelandRaider entity) {
            return texture("raider_" + (entity.getVariant() % WastelandRaider.VARIANTS + 1));
        }
    }

    /** A player-shaped model that draws its bow like a skeleton does. */
    static class RaiderModel extends PlayerModel<WastelandRaider> {
        RaiderModel(net.minecraft.client.model.geom.ModelPart root) {
            super(root, false);
        }

        @Override
        public void prepareMobModel(WastelandRaider entity, float limbSwing, float limbSwingAmount, float partialTick) {
            rightArmPose = HumanoidModel.ArmPose.EMPTY;
            leftArmPose = HumanoidModel.ArmPose.EMPTY;
            boolean bow = entity.getItemInHand(InteractionHand.MAIN_HAND).is(Items.BOW);
            HumanoidModel.ArmPose pose = bow && entity.isAggressive() ? HumanoidModel.ArmPose.BOW_AND_ARROW
                    : entity.getMainHandItem().isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
            if (entity.getMainArm() == HumanoidArm.RIGHT) rightArmPose = pose;
            else leftArmPose = pose;
            super.prepareMobModel(entity, limbSwing, limbSwingAmount, partialTick);
        }
    }
}
