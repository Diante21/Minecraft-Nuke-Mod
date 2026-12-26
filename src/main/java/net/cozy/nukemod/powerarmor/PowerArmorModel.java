package net.cozy.nukemod.powerarmor;

import net.cozy.nukemod.NukeMod;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

/** The plates of one piece of power armor, around the shape of a player. */
final class PowerArmorModel extends HumanoidModel<LivingEntity> {

    static final ModelLayerLocation FRAME = new ModelLayerLocation(new ResourceLocation(NukeMod.MOD_ID, "power_armor"), "frame");

    PowerArmorModel(ModelPart root) {
        super(root);
    }

    static ModelLayerLocation layer(EquipmentSlot slot) {
        return new ModelLayerLocation(new ResourceLocation(NukeMod.MOD_ID, "power_armor"), slot.getName());
    }

    static LayerDefinition create(EquipmentSlot slot) {
        MeshDefinition mesh = empty();
        PartDefinition root = mesh.getRoot();
        switch (slot) {
            case HEAD -> {
                part(root, "head", 0, 0, 0,
                        new int[][]{{0, 0, -5, -9, -5, 10, 10, 10}, {12, 70, -2, -3, -7, 4, 3, 2}, {54, 50, -6, -6, -2, 1, 4, 4}, {64, 50, 5, -6, -2, 1, 4, 4}, {70, 62, 3, -11, -2, 2, 2, 4}});
            }
            case CHEST -> {
                part(root, "body", 0, 0, 0,
                        new int[][]{{40, 0, -6, -1, -4, 12, 9, 8}, {82, 62, -4, 1, -5, 8, 5, 1}, {28, 36, -5, -1, 4, 10, 9, 3}, {100, 62, -2, 1, 7, 4, 5, 1}, {24, 70, -5, -4, 5, 2, 3, 2}, {32, 70, 3, -4, 5, 2, 3, 2}});
                part(root, "right_arm", -5, 2, 0,
                        new int[][]{{48, 20, -6, -4, -4, 5, 7, 8}, {10, 62, -5, -5, -3, 3, 1, 6}, {74, 50, -4, 3, -3, 5, 2, 6}, {54, 36, -5, 5, -3, 6, 6, 6}, {96, 50, -6, 6, -2, 1, 4, 4}});
                part(root, "left_arm", 5, 2, 0,
                        new int[][]{{74, 20, 1, -4, -4, 5, 7, 8}, {28, 62, 2, -5, -3, 3, 1, 6}, {106, 50, -1, 3, -3, 5, 2, 6}, {78, 36, -1, 5, -3, 6, 6, 6}, {0, 62, 5, 6, -2, 1, 4, 4}});
            }
            case LEGS -> {
                part(root, "body", 0, 0, 0,
                        new int[][]{{22, 50, -5, 8, -3, 10, 4, 6}, {40, 70, -2, 8, -4, 4, 3, 1}});
                part(root, "right_leg", -1.9f, 12, 0,
                        new int[][]{{102, 36, -3, 0, -3, 5, 6, 6}});
                part(root, "left_leg", 1.9f, 12, 0,
                        new int[][]{{0, 50, -2, 0, -3, 5, 6, 6}});
            }
            default -> {
                part(root, "right_leg", -1.9f, 12, 0,
                        new int[][]{{100, 20, -4, 6, -4, 6, 6, 8}, {110, 62, -3, 4, -5, 4, 4, 2}, {50, 70, -3, 10, -6, 4, 2, 2}});
                part(root, "left_leg", 1.9f, 12, 0,
                        new int[][]{{0, 36, -2, 6, -4, 6, 6, 8}, {0, 70, -1, 4, -5, 4, 4, 2}, {62, 70, -1, 10, -6, 4, 2, 2}});
            }
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** What the plates hang on. It is only visible when nobody is inside. */
    static LayerDefinition createFrame() {
        MeshDefinition mesh = empty();
        PartDefinition root = mesh.getRoot();
        part(root, "body", 0, 0, 0,
                new int[][]{{80, 0, -4, 0, -2, 8, 12, 4}});
        part(root, "right_arm", -5, 2, 0,
                new int[][]{{104, 0, -3, -2, -2, 4, 12, 4}});
        part(root, "left_arm", 5, 2, 0,
                new int[][]{{0, 20, -1, -2, -2, 4, 12, 4}});
        part(root, "right_leg", -1.9f, 12, 0,
                new int[][]{{16, 20, -2, 0, -2, 4, 12, 4}});
        part(root, "left_leg", 1.9f, 12, 0,
                new int[][]{{32, 20, -2, 0, -2, 4, 12, 4}});
        part(root, "head", 0, 0, 0,
                new int[][]{{46, 62, -3, -1, -3, 6, 1, 6}});
        return LayerDefinition.create(mesh, 128, 128);
    }

    // All parts of a player's model, with nothing in them
    private static MeshDefinition empty() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0);
        PartDefinition root = mesh.getRoot();
        for (String name : new String[]{"head", "hat", "body"}) part(root, name, 0, 0, 0);
        part(root, "right_arm", -5, 2, 0);
        part(root, "left_arm", 5, 2, 0);
        part(root, "right_leg", -1.9f, 12, 0);
        part(root, "left_leg", 1.9f, 12, 0);
        return mesh;
    }

    // Cubes of {texture u, v, x, y, z, width, height, depth}, in pixels from the part's pivot
    private static void part(PartDefinition root, String name, float x, float y, float z, int[]... cubes) {
        CubeListBuilder builder = CubeListBuilder.create();
        for (int[] c : cubes) builder.texOffs(c[0], c[1]).addBox(c[2], c[3], c[4], c[5], c[6], c[7]);
        root.addOrReplaceChild(name, builder, PartPose.offset(x, y, z));
    }

    /** The pose of an empty suit. A wreck hangs its head. */
    void stand(boolean wrecked) {
        setAllVisible(true);
        for (ModelPart part : new ModelPart[]{head, hat, body, rightArm, leftArm, rightLeg, leftLeg}) part.resetPose();
        young = false;
        rightArm.zRot = 0.1f;
        leftArm.zRot = -0.1f;
        if (!wrecked) return;
        head.xRot = 0.55f;
        head.zRot = 0.12f;
        rightArm.xRot = -0.25f;
        leftArm.zRot = -0.03f;
    }
}
