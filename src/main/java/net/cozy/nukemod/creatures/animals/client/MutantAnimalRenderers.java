package net.cozy.nukemod.creatures.animals.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.creatures.animals.MutantAnimals;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.SheepFurModel;
import net.minecraft.client.model.SheepModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ChickenRenderer;
import net.minecraft.client.renderer.entity.CowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.PigRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The mutant animals: the normal shapes with sickly hides, and glowing growths on their backs. */
@Mod.EventBusSubscriber(modid = NukeMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MutantAnimalRenderers {

    private static final ModelLayerLocation COW_GROWTHS = growthLayer("mutant_cow");
    private static final ModelLayerLocation SHEEP_GROWTHS = growthLayer("mutant_sheep");
    private static final ModelLayerLocation PIG_GROWTHS = growthLayer("mutant_pig");
    private static final ModelLayerLocation CHICKEN_GROWTHS = growthLayer("mutant_chicken");

    private MutantAnimalRenderers() {
    }

    private static ModelLayerLocation growthLayer(String name) {
        return new ModelLayerLocation(new ResourceLocation(NukeMod.MOD_ID, name), "growths");
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation(NukeMod.MOD_ID, "textures/entity/" + name + ".png");
    }

    @SubscribeEvent
    public static void onRegisterLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        // x, y, z of each lump's corner, then its size. Y points down and the ground is at 24
        event.registerLayerDefinition(COW_GROWTHS, () -> growths(new float[][]{
                {1, 0, -5, 4}, {-5, 0.5f, 2, 3}, {-2, 0.5f, 6, 3}, {5, 4, 3, 2}, {-7, 6, -4, 2}}));
        event.registerLayerDefinition(SHEEP_GROWTHS, () -> growths(new float[][]{
                {-3, 2.5f, -5, 4}, {1, 3, 2, 3}, {4.5f, 6, -2, 2}, {-6.5f, 7, 3, 2}}));
        event.registerLayerDefinition(PIG_GROWTHS, () -> growths(new float[][]{
                {-4, 8, -4, 4}, {1, 8.5f, 1, 3}, {4, 12, 4, 2}, {-6, 12, 2, 2}}));
        event.registerLayerDefinition(CHICKEN_GROWTHS, () -> growths(new float[][]{
                {-2, 11.5f, 0, 2}, {0.5f, 12, -2, 2}}));
    }

    private static LayerDefinition growths(float[][] lumps) {
        MeshDefinition mesh = new MeshDefinition();
        CubeListBuilder cubes = CubeListBuilder.create();
        for (float[] lump : lumps) cubes.texOffs(0, 0).addBox(lump[0], lump[1], lump[2], lump[3], lump[3], lump[3]);
        mesh.getRoot().addOrReplaceChild("growths", cubes, PartPose.ZERO);
        return LayerDefinition.create(mesh, 16, 16);
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(MutantAnimals.COW.get(), CowLook::new);
        event.registerEntityRenderer(MutantAnimals.SHEEP.get(), SheepLook::new);
        event.registerEntityRenderer(MutantAnimals.PIG.get(), PigLook::new);
        event.registerEntityRenderer(MutantAnimals.CHICKEN.get(), ChickenLook::new);
        event.registerEntityRenderer(MutantAnimals.THROWN_RAD_EGG.get(), ThrownItemRenderer::new);
    }

    private static class CowLook extends CowRenderer {
        CowLook(EntityRendererProvider.Context context) {
            super(context);
            addLayer(new GrowthsLayer<>(this, context.bakeLayer(COW_GROWTHS)));
        }

        @Override
        public ResourceLocation getTextureLocation(Cow cow) {
            return texture("mutant_cow");
        }
    }

    private static class PigLook extends PigRenderer {
        PigLook(EntityRendererProvider.Context context) {
            super(context);
            addLayer(new GrowthsLayer<>(this, context.bakeLayer(PIG_GROWTHS)));
        }

        @Override
        public ResourceLocation getTextureLocation(Pig pig) {
            return texture("mutant_pig");
        }
    }

    private static class ChickenLook extends ChickenRenderer {
        ChickenLook(EntityRendererProvider.Context context) {
            super(context);
            addLayer(new GrowthsLayer<>(this, context.bakeLayer(CHICKEN_GROWTHS)));
        }

        @Override
        public ResourceLocation getTextureLocation(Chicken chicken) {
            return texture("mutant_chicken");
        }
    }

    // Not a SheepRenderer, because that always adds the normal fleece
    private static class SheepLook extends MobRenderer<Sheep, SheepModel<Sheep>> {
        SheepLook(EntityRendererProvider.Context context) {
            super(context, new SheepModel<>(context.bakeLayer(ModelLayers.SHEEP)), 0.7f);
            addLayer(new PatchyFleeceLayer(this, new SheepFurModel<>(context.bakeLayer(ModelLayers.SHEEP_FUR))));
            addLayer(new GrowthsLayer<>(this, context.bakeLayer(SHEEP_GROWTHS)));
        }

        @Override
        public ResourceLocation getTextureLocation(Sheep sheep) {
            return texture("mutant_sheep");
        }
    }

    private static class PatchyFleeceLayer extends RenderLayer<Sheep, SheepModel<Sheep>> {
        private final SheepFurModel<Sheep> model;

        PatchyFleeceLayer(RenderLayerParent<Sheep, SheepModel<Sheep>> parent, SheepFurModel<Sheep> model) {
            super(parent);
            this.model = model;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Sheep sheep, float limbSwing,
                           float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
            if (sheep.isSheared() || sheep.isInvisible()) return;
            float[] color = Sheep.getColorArray(sheep.getColor());
            coloredCutoutModelCopyLayerRender(getParentModel(), model, texture("mutant_sheep_fur"), pose, buffers, light,
                    sheep, limbSwing, limbSwingAmount, age, headYaw, headPitch, partialTick, color[0], color[1], color[2]);
        }
    }

    /** Lumps that glow in the dark. The young haven't grown any yet. */
    private static class GrowthsLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
        private static final ResourceLocation TEXTURE = texture("mutant_growth");
        private static final int GLOW_LIGHT = 0xF000F0;
        private final ModelPart growths;

        GrowthsLayer(RenderLayerParent<T, M> parent, ModelPart growths) {
            super(parent);
            this.growths = growths;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, T animal, float limbSwing,
                           float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
            if (animal.isBaby() || animal.isInvisible()) return;
            growths.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), GLOW_LIGHT,
                    LivingEntityRenderer.getOverlayCoords(animal, 0));
        }
    }
}
