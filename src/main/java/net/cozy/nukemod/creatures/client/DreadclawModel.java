package net.cozy.nukemod.creatures.client;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.creatures.DreadclawEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import static net.cozy.nukemod.creatures.client.ModelParts.part;

/** Walks upright on bent legs, with a long tail for balance and claws that nearly reach the ground. */
public class DreadclawModel extends HierarchicalModel<DreadclawEntity> {

    public static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(NukeMod.MOD_ID, "dreadclaw"), "main");

    private final ModelPart root;

    public DreadclawModel(ModelPart root) {
        this.root = root;
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = part(root, "body", 0, 6, 3, 0.5f, 0, 0,
                new int[][]{{56, 0, -7, -17, -5, 14, 10, 10}, {0, 39, -5, -8, -3, 10, 7, 8}, {68, 39, -6, -2, -4, 12, 6, 8}, {44, 79, -1, -17, 5, 2, 5, 3}, {86, 79, -1, -11, 5, 2, 4, 3}, {72, 88, -1, -5, 5, 2, 3, 2}});
        PartDefinition neck = part(body, "neck", 0, -15, -3, -0.1f, 0, 0,
                new int[][]{{0, 54, -3, -5, -4, 6, 7, 7}});
        PartDefinition head = part(neck, "head", 0, -4, -2, -0.35f, 0, 0,
                new int[][]{{36, 39, -4, -5, -6, 8, 7, 8}, {84, 68, -3, -3, -12, 6, 3, 6}});
        part(head, "jaw", 0, 1, -4, 0.15f, 0, 0,
                new int[][]{{56, 68, -3, 0, -7, 6, 2, 8}, {96, 79, -3, -1, -7, 6, 1, 5}});
        PartDefinition tail1 = part(root, "tail1", 0, 5, 7, -0.35f, 0, 0,
                new int[][]{{22, 21, -3, -3, 0, 6, 6, 10}});
        PartDefinition tail2 = part(tail1, "tail2", 0, 0, 9, 0.05f, 0, 0,
                new int[][]{{26, 54, -2, -2, 0, 4, 4, 10}});
        part(tail2, "tail3", 0, 0, 9, 0.25f, 0, 0,
                new int[][]{{54, 54, -1, -1, 0, 2, 2, 10}});
        PartDefinition rightHorn = part(head, "right_horn", -3, -4, 1, 0.35f, -0.5f, 0.0f,
                new int[][]{{54, 79, -1, -1, 0, 2, 2, 6}});
        PartDefinition leftHorn = part(head, "left_horn", 3, -4, 1, 0.35f, 0.5f, -0.0f,
                new int[][]{{70, 79, -1, -1, 0, 2, 2, 6}});
        part(rightHorn, "right_horn_tip", 0, 0, 5, 0.7f, 0.35f, 0.0f,
                new int[][]{{0, 88, 0, 0, 0, 1, 1, 5}});
        part(leftHorn, "left_horn_tip", 0, 0, 5, 0.7f, -0.35f, -0.0f,
                new int[][]{{12, 88, -1, 0, 0, 1, 1, 5}});
        PartDefinition rightArm = part(body, "right_arm", -7, -14, 0, -0.55f, 0.0f, 0.2f,
                new int[][]{{104, 0, -5, -2, -3, 5, 12, 6}, {24, 88, -6, -3, -1, 3, 4, 2}});
        PartDefinition leftArm = part(body, "left_arm", 7, -14, 0, -0.55f, -0.0f, -0.2f,
                new int[][]{{0, 21, 0, -2, -3, 5, 12, 6}, {34, 88, 3, -3, -1, 3, 4, 2}});
        PartDefinition rightForearm = part(rightArm, "right_forearm", -2, 9, 0, -0.75f, 0.0f, -0.1f,
                new int[][]{{54, 21, -2, 0, -2, 4, 12, 4}, {0, 79, -3, 10, -3, 6, 4, 5}});
        PartDefinition leftForearm = part(leftArm, "left_forearm", 2, 9, 0, -0.75f, -0.0f, 0.1f,
                new int[][]{{70, 21, -2, 0, -2, 4, 12, 4}, {22, 79, -3, 10, -3, 6, 4, 5}});
        part(rightForearm, "right_claws", 0, 13, -1, -0.15f, 0.0f, 0.0f,
                new int[][]{{90, 54, -3, 0, -2, 1, 9, 2}, {78, 54, -1, 0, -2, 1, 10, 2}, {96, 54, 1, 0, -2, 1, 9, 2}, {44, 88, 2, -1, 1, 1, 5, 1}});
        part(leftForearm, "left_claws", 0, 13, -1, -0.15f, -0.0f, -0.0f,
                new int[][]{{102, 54, 2, 0, -2, 1, 9, 2}, {84, 54, 0, 0, -2, 1, 10, 2}, {108, 54, -2, 0, -2, 1, 9, 2}, {48, 88, -3, -1, 1, 1, 5, 1}});
        PartDefinition rightLeg = part(root, "right_leg", -4, 6, 3, -0.55f, 0.0f, 0.05f,
                new int[][]{{0, 0, -4, -3, -4, 6, 13, 8}});
        PartDefinition leftLeg = part(root, "left_leg", 4, 6, 3, -0.55f, -0.0f, -0.05f,
                new int[][]{{28, 0, -2, -3, -4, 6, 13, 8}});
        PartDefinition rightShin = part(rightLeg, "right_shin", -1, 9, 0, 1.05f, 0.0f, 0.0f,
                new int[][]{{86, 21, -2, -1, -2, 4, 11, 5}});
        PartDefinition leftShin = part(leftLeg, "left_shin", 1, 9, 0, 1.05f, -0.0f, -0.0f,
                new int[][]{{104, 21, -2, -1, -2, 4, 11, 5}});
        part(rightShin, "right_foot", 0, 9, 1, -0.5f, 0.0f, 0.0f,
                new int[][]{{0, 68, -3, 0, -6, 6, 3, 8}, {80, 88, -3, 1, -9, 1, 2, 3}, {52, 88, 0, 1, -10, 1, 2, 4}, {88, 88, 2, 1, -9, 1, 2, 3}});
        part(leftShin, "left_foot", 0, 9, 1, -0.5f, -0.0f, -0.0f,
                new int[][]{{28, 68, -3, 0, -6, 6, 3, 8}, {96, 88, 2, 1, -9, 1, 2, 3}, {62, 88, -1, 1, -10, 1, 2, 4}, {104, 88, -3, 1, -9, 1, 2, 3}});
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(DreadclawEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        ModelPart body = root.getChild("body"), neck = body.getChild("neck"), head = neck.getChild("head"), jaw = head.getChild("jaw");
        float stride = Mth.cos(limbSwing * 0.5f) * limbSwingAmount, breath = Mth.sin(ageInTicks * 0.08f);
        body.xRot += limbSwingAmount * 0.25f + breath * 0.02f;
        neck.xRot -= limbSwingAmount * 0.15f;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.6f - limbSwingAmount * 0.1f;
        neck.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.4f;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.5f;
        // One arm after the other
        float strike = Mth.sin(attackTime * Mth.PI);
        boolean right = entity.strikesWithRight();
        jaw.xRot += (entity.isAggressive() ? 0.35f + breath * 0.08f : 0) + strike * 0.3f;
        for (String side : new String[]{"right", "left"}) {
            float sign = side.equals("right") ? 1 : -1;
            ModelPart leg = root.getChild(side + "_leg"), shin = leg.getChild(side + "_shin"), foot = shin.getChild(side + "_foot");
            float step = stride * sign;
            leg.xRot += step * 0.8f;
            shin.xRot += Math.max(0, -step) * 0.5f;
            foot.xRot -= step * 0.4f;
            ModelPart arm = body.getChild(side + "_arm"), forearm = arm.getChild(side + "_forearm");
            float swipe = right == (sign > 0) ? strike : strike * 0.2f;
            arm.xRot -= step * 0.4f + swipe * 1.5f;
            arm.zRot += sign * (swipe * 0.5f + breath * 0.03f + (entity.isAggressive() ? 0.25f : 0));
            forearm.xRot += swipe * 0.5f;
        }
        ModelPart tail1 = root.getChild("tail1"), tail2 = tail1.getChild("tail2");
        float sway = Mth.sin(ageInTicks * 0.05f) * 0.15f + Mth.cos(limbSwing * 0.5f) * 0.2f * limbSwingAmount;
        tail1.yRot = sway;
        tail2.yRot = sway;
        tail2.getChild("tail3").yRot = sway * 1.4f;
    }
}
