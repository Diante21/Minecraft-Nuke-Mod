package net.cozy.nukemod.creatures.client;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.creatures.SewerGatorEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import static net.cozy.nukemod.creatures.client.ModelParts.part;

/** Low and long. It swims with its tail and snaps with its whole head. */
public class GatorModel extends HierarchicalModel<SewerGatorEntity> {

    public static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(NukeMod.MOD_ID, "sewer_gator"), "main");

    private final ModelPart root;

    public GatorModel(ModelPart root) {
        this.root = root;
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        part(root, "body", 0, 18, 0, 0.0f, 0.0f, 0.0f,
                new int[][]{{0, 0, -6, -4, -9, 12, 7, 18}, {60, 0, -5, 2, -8, 10, 2, 16}, {0, 25, -4, -5, -8, 2, 1, 16}, {36, 25, 2, -5, -8, 2, 1, 16}});
        PartDefinition head = part(root, "head", 0, 17, -9, 0.0f, 0.0f, 0.0f,
                new int[][]{{0, 57, -5, -3, -6, 10, 5, 6}, {34, 42, -4, -1, -17, 8, 3, 11}, {54, 78, -4, -5, -4, 2, 2, 3}, {64, 78, 2, -5, -4, 2, 2, 3}, {32, 57, -3, 2, -16, 6, 1, 10}});
        part(head, "jaw", 0, 2, -3, 0.0f, 0.0f, 0.0f,
                new int[][]{{72, 25, -4, 0, -13, 8, 2, 13}, {0, 68, -3, -1, -12, 6, 1, 9}});
        PartDefinition tail1 = part(root, "tail1", 0, 18, 9, 0.0f, 0.0f, 0.0f,
                new int[][]{{0, 42, -4, -3, 0, 8, 6, 9}, {30, 68, -1, -5, 1, 2, 2, 8}});
        PartDefinition tail2 = part(tail1, "tail2", 0, 0, 9, 0.0f, 0.0f, 0.0f,
                new int[][]{{72, 42, -3, -2, 0, 6, 4, 9}, {50, 68, -1, -4, 0, 2, 2, 8}});
        part(tail2, "tail3", 0, 0, 9, 0.0f, 0.0f, 0.0f,
                new int[][]{{102, 42, -1, -2, 0, 2, 3, 10}, {64, 57, 0, -4, 0, 1, 2, 9}});
        part(root, "right_front_leg", -6, 19, -6, 0.0f, 0.0f, 0.0f,
                new int[][]{{70, 68, -3, -1, -2, 3, 5, 4}, {98, 68, -4, 4, -4, 4, 1, 5}});
        part(root, "left_front_leg", 6, 19, -6, 0.0f, -0.0f, -0.0f,
                new int[][]{{84, 68, 0, -1, -2, 3, 5, 4}, {0, 78, 0, 4, -4, 4, 1, 5}});
        part(root, "right_hind_leg", -6, 19, 6, 0.0f, 0.0f, 0.0f,
                new int[][]{{84, 57, -3, -2, -2, 3, 6, 5}, {18, 78, -4, 4, -4, 4, 1, 5}});
        part(root, "left_hind_leg", 6, 19, 6, 0.0f, -0.0f, -0.0f,
                new int[][]{{100, 57, 0, -2, -2, 3, 6, 5}, {36, 78, 0, 4, -4, 4, 1, 5}});
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(SewerGatorEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        ModelPart head = root.getChild("head"), jaw = head.getChild("jaw");
        boolean swims = entity.isInWater();
        float bite = Mth.sin(attackTime * Mth.PI), pace = swims ? 0.4f : 0.9f;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.5f;
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.4f - bite * 0.45f;
        jaw.xRot = (entity.isAggressive() ? 0.3f : 0.05f) + bite * 0.7f + Math.max(0, Mth.sin(ageInTicks * 0.05f)) * 0.08f;
        // A wave that runs down to the tip of the tail
        ModelPart tail1 = root.getChild("tail1"), tail2 = tail1.getChild("tail2"), tail3 = tail2.getChild("tail3");
        float strength = 0.08f + limbSwingAmount * (swims ? 0.45f : 0.25f), wave = ageInTicks * 0.08f + limbSwing * pace;
        tail1.yRot = Mth.sin(wave) * strength;
        tail2.yRot = Mth.sin(wave - 0.9f) * strength * 1.2f;
        tail3.yRot = Mth.sin(wave - 1.8f) * strength * 1.4f;
        root.getChild("body").yRot = -Mth.sin(wave) * strength * 0.2f;
        float stride = swims ? 0 : Mth.cos(limbSwing * pace) * limbSwingAmount;
        for (String side : new String[]{"right", "left"}) {
            float sign = side.equals("right") ? 1 : -1;
            ModelPart front = root.getChild(side + "_front_leg"), hind = root.getChild(side + "_hind_leg");
            front.xRot = swims ? 1.1f : stride * sign;
            hind.xRot = swims ? 1.2f : -stride * sign;
        }
    }
}
