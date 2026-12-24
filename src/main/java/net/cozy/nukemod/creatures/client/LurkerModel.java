package net.cozy.nukemod.creatures.client;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.creatures.BogLurkerEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** A crab the size of a pig, with moss on its shell. */
public class LurkerModel extends HierarchicalModel<BogLurkerEntity> {

    public static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(NukeMod.MOD_ID, "bog_lurker"), "main");

    private final ModelPart root;

    public LurkerModel(ModelPart root) {
        this.root = root;
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-8, -6, -6, 16, 7, 13)
                        .texOffs(46, 20).addBox(-6, -8, -3, 12, 2, 9)
                        .texOffs(58, 0).addBox(-6, 1, -6, 12, 3, 11)
                        .texOffs(102, 20).addBox(-5, -2, -8, 10, 4, 2),
                PartPose.offsetAndRotation(0, 15, 0, 0, 0, 0));
        root.addOrReplaceChild("right_eye", CubeListBuilder.create()
                        .texOffs(0, 32).addBox(-0.5f, -4, -0.5f, 1, 4, 1)
                        .texOffs(28, 32).addBox(-1, -6, -1, 2, 2, 2),
                PartPose.offsetAndRotation(-3, 10, -6, -0.2f, 0, -0.15f));
        PartDefinition rightArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(0, 20).addBox(-2, -2, -7, 4, 4, 8),
                PartPose.offsetAndRotation(-8, 15, -4, 0, 0.35f, 0));
        rightArm.addOrReplaceChild("right_claw", CubeListBuilder.create()
                        .texOffs(24, 20).addBox(-3, -4, -5, 6, 7, 5)
                        .texOffs(104, 0).addBox(-3, -3.5f, -12, 3, 5, 7)
                        .texOffs(88, 20).addBox(1, -2.5f, -10, 2, 4, 5),
                PartPose.offsetAndRotation(0, 0, -7, 0, -0.55f, 0));
        root.addOrReplaceChild("right_leg0", CubeListBuilder.create()
                        .texOffs(4, 32).addBox(-10, -1, -1, 10, 2, 2),
                PartPose.offsetAndRotation(-7, 17, -2, 0, -0.3f, -0.62f));
        root.addOrReplaceChild("right_leg1", CubeListBuilder.create()
                        .texOffs(4, 32).addBox(-10, -1, -1, 10, 2, 2),
                PartPose.offsetAndRotation(-7, 17, 2, 0, 0, -0.62f));
        root.addOrReplaceChild("right_leg2", CubeListBuilder.create()
                        .texOffs(4, 32).addBox(-10, -1, -1, 10, 2, 2),
                PartPose.offsetAndRotation(-7, 17, 6, 0, 0.3f, -0.62f));
        root.addOrReplaceChild("left_eye", CubeListBuilder.create()
                        .texOffs(0, 32).addBox(-0.5f, -4, -0.5f, 1, 4, 1)
                        .texOffs(28, 32).addBox(-1, -6, -1, 2, 2, 2),
                PartPose.offsetAndRotation(3, 10, -6, -0.2f, 0, 0.15f));
        PartDefinition leftArm = root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(0, 20).addBox(-2, -2, -7, 4, 4, 8),
                PartPose.offsetAndRotation(8, 15, -4, 0, -0.35f, 0));
        leftArm.addOrReplaceChild("left_claw", CubeListBuilder.create()
                        .texOffs(24, 20).addBox(-3, -4, -5, 6, 7, 5)
                        .texOffs(104, 0).addBox(-3, -3.5f, -12, 3, 5, 7)
                        .texOffs(88, 20).addBox(1, -2.5f, -10, 2, 4, 5),
                PartPose.offsetAndRotation(0, 0, -7, 0, 0.55f, 0));
        root.addOrReplaceChild("left_leg0", CubeListBuilder.create()
                        .texOffs(4, 32).addBox(0, -1, -1, 10, 2, 2),
                PartPose.offsetAndRotation(7, 17, -2, 0, 0.3f, 0.62f));
        root.addOrReplaceChild("left_leg1", CubeListBuilder.create()
                        .texOffs(4, 32).addBox(0, -1, -1, 10, 2, 2),
                PartPose.offsetAndRotation(7, 17, 2, 0, 0, 0.62f));
        root.addOrReplaceChild("left_leg2", CubeListBuilder.create()
                        .texOffs(4, 32).addBox(0, -1, -1, 10, 2, 2),
                PartPose.offsetAndRotation(7, 17, 6, 0, -0.3f, 0.62f));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(BogLurkerEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        for (int i = 0; i < 3; i++) {
            float step = limbSwing * 1.4f + i * 2.1f;
            float swing = Mth.cos(step) * 0.5f * limbSwingAmount, lift = Math.max(0, Mth.sin(step)) * 0.45f * limbSwingAmount;
            ModelPart right = root.getChild("right_leg" + i), left = root.getChild("left_leg" + i);
            right.yRot += swing;
            right.zRot += lift;
            left.yRot += swing;
            left.zRot -= lift;
        }
        float strike = Mth.sin(attackTime * Mth.PI), raise = entity.isAggressive() ? 0.45f : 0.05f;
        ModelPart right = root.getChild("right_arm"), left = root.getChild("left_arm");
        right.xRot -= raise + Mth.sin(ageInTicks * 0.09f) * 0.05f;
        left.xRot -= raise + Mth.cos(ageInTicks * 0.09f) * 0.05f;
        right.yRot -= strike * 0.6f;
        left.yRot += strike * 0.6f;
        root.getChild("right_eye").yRot = netHeadYaw * Mth.DEG_TO_RAD;
        root.getChild("left_eye").yRot = netHeadYaw * Mth.DEG_TO_RAD;
    }
}
