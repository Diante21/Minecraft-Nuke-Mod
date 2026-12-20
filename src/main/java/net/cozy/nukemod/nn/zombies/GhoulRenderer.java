package net.cozy.nukemod.nn.zombies;

import net.cozy.nukemod.NukeMod;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.AbstractZombieRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Zombie;

public class GhoulRenderer extends AbstractZombieRenderer<SmartZombieEntity, GhoulModel> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(NukeMod.MOD_ID, "textures/entity/ghoul.png");
    private static final RenderType EYES = RenderType.eyes(
            ResourceLocation.fromNamespaceAndPath(NukeMod.MOD_ID, "textures/entity/ghoul_eyes.png"));

    public GhoulRenderer(EntityRendererProvider.Context context) {
        super(context,
                new GhoulModel(context.bakeLayer(GhoulModel.LAYER)),
                new GhoulModel(context.bakeLayer(ModelLayers.ZOMBIE_INNER_ARMOR)),
                new GhoulModel(context.bakeLayer(ModelLayers.ZOMBIE_OUTER_ARMOR)));

        // Eyes that glow in the dark
        addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return EYES;
            }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(Zombie entity) {
        return TEXTURE;
    }
}
