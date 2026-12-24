package net.cozy.nukemod.creatures.client;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.creatures.MoleRatEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import static net.cozy.nukemod.creatures.client.ModelParts.part;

/** A bald, wrinkled digger. It dives into the ground nose first. */
public class MoleRatModel extends HierarchicalModel<MoleRatEntity> {

    public static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(NukeMod.MOD_ID, "mole_rat"), "main");

    private final ModelPart root;

    public MoleRatModel(ModelPart root) {
        this.root = root;
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        part(root, "body", 0, 17, 0, 0.0f, 0.0f, 0.0f,
                new int[][]{{0, 0, -4, -3, -6, 8, 7, 13}, {0, 20, -3, -4, -4, 6, 1, 8}});
        PartDefinition head = part(root, "head", 0, 17, -6, 0.1f, 0.0f, 0.0f,
                new int[][]{{42, 0, -3, -3, -5, 6, 6, 5}, {16, 29, -2, -1, -8, 4, 3, 3}, {42, 29, -1, 2, -8, 2, 3, 1}});
        PartDefinition tail = part(root, "tail", 0, 16, 7, -0.4f, 0.0f, 0.0f,
                new int[][]{{28, 20, -1, -1, 0, 2, 2, 5}});
        part(tail, "tail_tip", 0, 0, 5, 0.3f, 0.0f, 0.0f,
                new int[][]{{30, 29, 0, 0, 0, 1, 1, 5}});
        part(head, "right_ear", -3, -2, -1, 0.0f, 0.0f, -0.3f,
                new int[][]{{48, 29, -2, -1, 0, 2, 2, 1}});
        part(head, "left_ear", 3, -2, -1, 0.0f, -0.0f, 0.3f,
                new int[][]{{54, 29, 0, -1, 0, 2, 2, 1}});
        part(root, "right_front_leg", -3, 20, -4, 0.0f, 0.0f, 0.0f,
                new int[][]{{42, 20, -1, -1, -1, 2, 5, 2}, {0, 36, -2, 3, -3, 3, 1, 2}});
        part(root, "left_front_leg", 3, 20, -4, 0.0f, -0.0f, -0.0f,
                new int[][]{{50, 20, -1, -1, -1, 2, 5, 2}, {10, 36, -1, 3, -3, 3, 1, 2}});
        part(root, "right_hind_leg", -3, 20, 5, 0.0f, 0.0f, 0.0f,
                new int[][]{{0, 29, -1, -1, -1, 2, 5, 2}, {20, 36, -1, 3, -2, 2, 1, 1}});
        part(root, "left_hind_leg", 3, 20, 5, 0.0f, -0.0f, -0.0f,
                new int[][]{{8, 29, -1, -1, -1, 2, 5, 2}, {26, 36, -1, 3, -2, 2, 1, 1}});
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(MoleRatEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        ModelPart head = root.getChild("head"), tail = root.getChild("tail");
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.5f - Mth.sin(attackTime * Mth.PI) * 0.6f;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.7f;
        tail.yRot = Mth.cos(limbSwing * 0.9f) * 0.5f * limbSwingAmount + Mth.sin(ageInTicks * 0.07f) * 0.15f;
        float stride = Mth.cos(limbSwing * 0.9f) * 1.2f * limbSwingAmount;
        if (entity.isDigging()) stride = Mth.cos(ageInTicks * 1.6f) * 1.1f;
        root.getChild("right_front_leg").xRot = stride;
        root.getChild("left_front_leg").xRot = -stride;
        root.getChild("right_hind_leg").xRot = -stride;
        root.getChild("left_hind_leg").xRot = stride;
    }
}
