package net.cozy.nukemod.nn.zombies;

import net.cozy.nukemod.NukeMod;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.ZombieModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

// A starved, hunched zombie: thinner torso and legs, and long thin arms.
public class GhoulModel extends ZombieModel<SmartZombieEntity> {

    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(NukeMod.MOD_ID, "ghoul"), "main");

    private static final float HUNCH = 0.25f; // how far the torso leans forward, in radians

    public GhoulModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0);
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 16)
                .addBox(-3.5f, 0, -1.5f, 7, 12, 3), PartPose.ZERO);
        root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(40, 16)
                .addBox(-1.5f, -2, -1.5f, 3, 13, 3), PartPose.offset(-5, 2, 0));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(32, 48)
                .addBox(-1.5f, -2, -1.5f, 3, 13, 3), PartPose.offset(5, 2, 0));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 16)
                .addBox(-1.5f, 0, -1.5f, 3, 12, 3), PartPose.offset(-1.9f, 12, 0));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(16, 48)
                .addBox(-1.5f, 0, -1.5f, 3, 12, 3), PartPose.offset(1.9f, 12, 0));

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(SmartZombieEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);

        // Arms dangle until it attacks, instead of always being held out like a normal zombie's
        if (!entity.isAggressive()) {
            float swing = Mth.cos(limbSwing * 0.6662f) * limbSwingAmount;
            rightArm.xRot = -0.15f - swing;
            leftArm.xRot = -0.15f + swing;
            rightArm.yRot = 0;
            leftArm.yRot = 0;
            rightArm.zRot = 0.08f;
            leftArm.zRot = -0.08f;
        }

        // Lean forward, with the head pushed out in front and the hips behind
        body.xRot = HUNCH;
        body.z = -1.5f;
        head.z = -2.5f;
        rightArm.z -= 1.5f;
        leftArm.z -= 1.5f;
        rightLeg.z = 1.4f;
        leftLeg.z = 1.4f;
        hat.copyFrom(head);
    }
}
