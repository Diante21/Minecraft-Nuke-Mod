package net.cozy.nukemod.creatures.client;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.creatures.SentryBotEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import static net.cozy.nukemod.creatures.client.ModelParts.part;

/** A robot on tracks with a gun for one arm and a claw for the other. */
public class SentryBotModel extends HierarchicalModel<SentryBotEntity> {

    public static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(NukeMod.MOD_ID, "sentry_bot"), "main");

    private final ModelPart root;

    public SentryBotModel(ModelPart root) {
        this.root = root;
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        part(root, "tracks", 0, 24, 0, 0.0f, 0.0f, 0.0f,
                new int[][]{{0, 0, -8, -6, -8, 4, 6, 16}, {0, 22, 4, -6, -8, 4, 6, 16}, {0, 77, -4, -5, -4, 8, 3, 8}});
        part(root, "body", 0, 18, 0, 0.0f, 0.0f, 0.0f,
                new int[][]{{0, 44, -6, -11, -4, 12, 10, 8}, {0, 98, -4, -1, -3, 8, 2, 6}, {32, 77, -4, -9, 4, 8, 7, 3}});
        part(root, "head", 0, 7, 0, 0.0f, 0.0f, 0.0f,
                new int[][]{{30, 62, -4, -6, -4, 8, 6, 8}, {48, 98, -3, -4, -5, 6, 2, 1}, {44, 98, 3, -11, 1, 1, 5, 1}});
        part(root, "gun", -6, 10, 0, 0.0f, 0.0f, 0.0f,
                new int[][]{{0, 88, -3, -2, -2, 3, 6, 4}, {0, 62, -3, 3, -12, 3, 3, 12}, {0, 106, -2, 4, -14, 1, 1, 2}});
        part(root, "claw", 6, 10, 0, 0.0f, 0.0f, 0.0f,
                new int[][]{{14, 88, 0, -2, -2, 3, 6, 4}, {28, 88, 1, 3, -7, 2, 2, 8}, {28, 98, 0, 2, -10, 1, 4, 3}, {36, 98, 3, 2, -10, 1, 4, 3}});
        return LayerDefinition.create(mesh, 64, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(SentryBotEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        ModelPart head = root.getChild("head"), gun = root.getChild("gun"), claw = root.getChild("claw");
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.5f;
        gun.xRot = entity.isAggressive() ? headPitch * Mth.DEG_TO_RAD : 0.6f;
        claw.xRot = 0.5f + Mth.sin(ageInTicks * 0.06f) * 0.08f;
        // It rattles as it drives
        float shake = Mth.sin(ageInTicks * 1.6f) * limbSwingAmount * 0.25f;
        root.getChild("body").y += shake;
        head.y += shake;
    }
}
