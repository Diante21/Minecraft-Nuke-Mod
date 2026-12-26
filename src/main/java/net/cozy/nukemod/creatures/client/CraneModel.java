package net.cozy.nukemod.creatures.client;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.creatures.CraneEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import static net.cozy.nukemod.creatures.client.ModelParts.part;

/** A man in a suit, in a suit of golden armor. */
public class CraneModel extends HierarchicalModel<CraneEntity> {

    public static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(NukeMod.MOD_ID, "silas_crane"), "main");

    private final ModelPart root;

    public CraneModel(ModelPart root) {
        this.root = root;
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        part(root, "body", 0, 0, 0, 0.0f, 0.0f, 0.0f,
                new int[][]{{0, 0, -8, -14, -5, 16, 12, 10}, {80, 39, -6, -2, -4, 12, 5, 8}, {90, 54, -4, -13, -6, 8, 9, 1}, {8, 67, -1, -13, -7, 2, 8, 1}, {48, 39, -6, -13, 5, 12, 10, 4}, {14, 67, -5, -17, 5, 2, 4, 2}, {22, 67, 3, -17, 5, 2, 4, 2}});
        part(root, "head", 0, -14, 0, 0.0f, 0.0f, 0.0f,
                new int[][]{{48, 22, -4, -8, -4, 8, 8, 8}, {26, 54, -5, -2, -5, 10, 2, 10}});
        PartDefinition rightArm = part(root, "right_arm", -8, -11, 0, 0.0f, 0.0f, 0.0f,
                new int[][]{{80, 22, -6, -4, -4, 6, 7, 8}, {108, 22, -5, 3, -3, 4, 9, 6}});
        PartDefinition leftArm = part(root, "left_arm", 8, -11, 0, 0.0f, -0.0f, -0.0f,
                new int[][]{{0, 39, 0, -4, -4, 6, 7, 8}, {28, 39, 1, 3, -3, 4, 9, 6}});
        part(root, "right_leg", -4, 3, 0, 0.0f, 0.0f, 0.0f,
                new int[][]{{0, 22, -3, 0, -3, 6, 11, 6}, {52, 0, -4, 11, -5, 8, 10, 9}});
        part(root, "left_leg", 4, 3, 0, 0.0f, -0.0f, -0.0f,
                new int[][]{{24, 22, -3, 0, -3, 6, 11, 6}, {86, 0, -4, 11, -5, 8, 10, 9}});
        part(rightArm, "gun", -3, 12, 0, 0.0f, 0.0f, 0.0f,
                new int[][]{{0, 54, -3, -3, -3, 6, 6, 7}, {108, 54, -2, 3, -2, 2, 8, 2}, {116, 54, 0, 3, -2, 2, 8, 2}, {0, 67, -1, 3, 0, 2, 8, 2}});
        part(leftArm, "fist", 3, 12, 0, 0.0f, 0.0f, 0.0f,
                new int[][]{{66, 54, -3, 0, -3, 6, 6, 6}});
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(CraneEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        ModelPart body = root.getChild("body"), head = root.getChild("head");
        ModelPart right = root.getChild("right_arm"), left = root.getChild("left_arm");
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.7f;
        float stride = Mth.cos(limbSwing * 0.5f) * limbSwingAmount, breath = Mth.sin(ageInTicks * 0.07f) * 0.03f;
        root.getChild("right_leg").xRot = stride * 0.8f;
        root.getChild("left_leg").xRot = -stride * 0.8f;
        body.yRot = stride * 0.08f;
        // The gun points at what he looks at
        right.xRot = entity.isAggressive() ? head.xRot - Mth.HALF_PI : -stride * 0.4f - 0.2f;
        right.yRot = entity.isAggressive() ? head.yRot * 0.6f : 0;
        right.getChild("gun").yRot = entity.isAggressive() ? ageInTicks * 0.6f : 0;
        right.zRot = 0.08f + breath;
        left.xRot = stride * 0.4f;
        left.zRot = -0.12f - breath;
    }
}
