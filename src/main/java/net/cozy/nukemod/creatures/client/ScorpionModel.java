package net.cozy.nukemod.creatures.client;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.creatures.GlassScorpionEntity;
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

/** Eight legs, two claws and a tail that whips over the back when it strikes. */
public class ScorpionModel extends HierarchicalModel<GlassScorpionEntity> {

    public static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(NukeMod.MOD_ID, "glass_scorpion"), "main");

    private final ModelPart root;

    public ScorpionModel(ModelPart root) {
        this.root = root;
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4, -3, -6, 8, 5, 11)
                        .texOffs(0, 34).addBox(-3, -2, -9, 6, 4, 3),
                PartPose.offsetAndRotation(0, 18, 0, 0, 0, 0));
        PartDefinition tail1 = root.addOrReplaceChild("tail1", CubeListBuilder.create()
                        .texOffs(0, 16).addBox(-2.5f, -2, 0, 5, 4, 6),
                PartPose.offsetAndRotation(0, 17, 5, 0.45f, 0, 0));
        PartDefinition tail2 = tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(22, 16).addBox(-2, -1.5f, 0, 4, 3, 6),
                PartPose.offsetAndRotation(0, 0, 5.5f, 0.75f, 0, 0));
        PartDefinition tail3 = tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(42, 16).addBox(-1.5f, -1.5f, 0, 3, 3, 6),
                PartPose.offsetAndRotation(0, 0, 5.5f, 0.85f, 0, 0));
        tail3.addOrReplaceChild("sting", CubeListBuilder.create()
                        .texOffs(18, 26).addBox(-2, -2, 0, 4, 4, 4)
                        .texOffs(18, 34).addBox(-0.5f, -0.5f, 4, 1, 1, 4),
                PartPose.offsetAndRotation(0, 0, 5.5f, 0.9f, 0, 0));
        PartDefinition rightArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(38, 0).addBox(-1.5f, -1, -7, 3, 3, 7),
                PartPose.offsetAndRotation(-4, 18, -5, 0, 0.5f, 0));
        rightArm.addOrReplaceChild("right_claw", CubeListBuilder.create()
                        .texOffs(0, 26).addBox(-2.5f, -1.5f, -4, 5, 4, 4)
                        .texOffs(34, 26).addBox(-2.5f, -1, -9, 2, 3, 5)
                        .texOffs(48, 26).addBox(1, -1, -8, 1.5f, 3, 4),
                PartPose.offsetAndRotation(0, 0, -6.5f, 0, -0.75f, 0));
        root.addOrReplaceChild("right_leg0", CubeListBuilder.create()
                        .texOffs(28, 34).addBox(-9, -1, -0.5f, 9, 1.5f, 1.5f),
                PartPose.offsetAndRotation(-4, 19, -3.5f, 0, -0.35f, -0.45f));
        root.addOrReplaceChild("right_leg1", CubeListBuilder.create()
                        .texOffs(28, 34).addBox(-9, -1, -0.5f, 9, 1.5f, 1.5f),
                PartPose.offsetAndRotation(-4, 19, -0.9f, 0, -0.1f, -0.45f));
        root.addOrReplaceChild("right_leg2", CubeListBuilder.create()
                        .texOffs(28, 34).addBox(-9, -1, -0.5f, 9, 1.5f, 1.5f),
                PartPose.offsetAndRotation(-4, 19, 1.7f, 0, 0.15f, -0.45f));
        root.addOrReplaceChild("right_leg3", CubeListBuilder.create()
                        .texOffs(28, 34).addBox(-9, -1, -0.5f, 9, 1.5f, 1.5f),
                PartPose.offsetAndRotation(-4, 19, 4.3f, 0, 0.4f, -0.45f));
        PartDefinition leftArm = root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(38, 0).addBox(-1.5f, -1, -7, 3, 3, 7),
                PartPose.offsetAndRotation(4, 18, -5, 0, -0.5f, 0));
        leftArm.addOrReplaceChild("left_claw", CubeListBuilder.create()
                        .texOffs(0, 26).addBox(-2.5f, -1.5f, -4, 5, 4, 4)
                        .texOffs(34, 26).addBox(-2.5f, -1, -9, 2, 3, 5)
                        .texOffs(48, 26).addBox(1, -1, -8, 1.5f, 3, 4),
                PartPose.offsetAndRotation(0, 0, -6.5f, 0, 0.75f, 0));
        root.addOrReplaceChild("left_leg0", CubeListBuilder.create()
                        .texOffs(28, 34).addBox(0, -1, -0.5f, 9, 1.5f, 1.5f),
                PartPose.offsetAndRotation(4, 19, -3.5f, 0, 0.35f, 0.45f));
        root.addOrReplaceChild("left_leg1", CubeListBuilder.create()
                        .texOffs(28, 34).addBox(0, -1, -0.5f, 9, 1.5f, 1.5f),
                PartPose.offsetAndRotation(4, 19, -0.9f, 0, 0.1f, 0.45f));
        root.addOrReplaceChild("left_leg2", CubeListBuilder.create()
                        .texOffs(28, 34).addBox(0, -1, -0.5f, 9, 1.5f, 1.5f),
                PartPose.offsetAndRotation(4, 19, 1.7f, 0, -0.15f, 0.45f));
        root.addOrReplaceChild("left_leg3", CubeListBuilder.create()
                        .texOffs(28, 34).addBox(0, -1, -0.5f, 9, 1.5f, 1.5f),
                PartPose.offsetAndRotation(4, 19, 4.3f, 0, -0.4f, 0.45f));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(GlassScorpionEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        for (int i = 0; i < 4; i++) {
            float step = limbSwing * 1.4f + i * 2.1f;
            float swing = Mth.cos(step) * 0.5f * limbSwingAmount, lift = Math.max(0, Mth.sin(step)) * 0.45f * limbSwingAmount;
            ModelPart right = root.getChild("right_leg" + i), left = root.getChild("left_leg" + i);
            right.yRot += swing;
            right.zRot += lift;
            left.yRot += swing;
            left.zRot -= lift;
        }
        // The tail sways, and strikes forwards
        float strike = Mth.sin(attackTime * Mth.PI), sway = Mth.sin(ageInTicks * 0.06f);
        ModelPart tail1 = root.getChild("tail1"), tail2 = tail1.getChild("tail2"), tail3 = tail2.getChild("tail3");
        tail1.xRot += strike * 0.5f + sway * 0.04f;
        tail1.yRot = Mth.sin(ageInTicks * 0.045f) * 0.12f;
        tail2.xRot += strike * 0.35f;
        tail3.xRot += strike * 0.2f + sway * 0.05f;
        float open = (entity.isAggressive() ? 0.35f : 0.1f) + strike * 0.4f;
        root.getChild("right_arm").yRot += open;
        root.getChild("left_arm").yRot -= open;
    }
}
