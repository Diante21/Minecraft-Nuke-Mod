package net.cozy.nukemod.creatures.client;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.creatures.MutantBomberEntity;
import net.cozy.nukemod.creatures.SuperMutantEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Items;

import static net.cozy.nukemod.creatures.client.ModelParts.part;

/** Moves like a person, but far wider. The bomber carries a bomb and the behemoth a hydrant on a pole. */
public class SuperMutantModel<T extends SuperMutantEntity> extends HumanoidModel<T> {

    public static final ModelLayerLocation LAYER = layer("super_mutant");
    public static final ModelLayerLocation BOMBER_LAYER = layer("mutant_bomber");
    public static final ModelLayerLocation BEHEMOTH_LAYER = layer("mutant_behemoth");

    private static final float SHOULDER = 8, HIP = 3;

    public SuperMutantModel(ModelPart root) {
        super(root);
    }

    private static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(new ResourceLocation(NukeMod.MOD_ID, name), "main");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        part(root, "head", 0, -2, -3, 0.0f, 0.0f, 0.0f,
                new int[][]{{48, 0, -4, -7, -4, 8, 8, 8}, {56, 41, -4, -1, -6, 8, 3, 4}, {94, 41, -4, -6, -5, 8, 2, 1}});
        part(root, "hat", 0, 0, 0, 0.0f, 0.0f, 0.0f);
        part(root, "body", 0, 0, 0, 0.0f, 0.0f, 0.0f,
                new int[][]{{0, 0, -8, -3, -4, 16, 9, 8}, {0, 30, -5, 6, -3, 10, 5, 6}, {32, 30, -6, 10, -4, 12, 3, 8}, {80, 41, -3, 13, -4, 6, 5, 1}, {26, 41, -5, -5, -2, 10, 3, 5}});
        part(root, "right_arm", -8, 1, 0, 0.0f, 0.0f, 0.0f,
                new int[][]{{80, 0, -5, -4, -3, 5, 9, 6}, {0, 17, -4, 5, -2, 4, 8, 5}, {0, 41, -5, 10, -3, 6, 2, 7}});
        part(root, "left_arm", 8, 1, 0, 0.0f, 0.0f, 0.0f,
                new int[][]{{102, 0, 0, -4, -3, 5, 9, 6}, {18, 17, 0, 5, -2, 4, 8, 5}, {36, 17, -1, -6, -4, 7, 5, 8}});
        part(root, "right_leg", -3, 12, 0, 0.0f, 0.0f, 0.0f,
                new int[][]{{66, 17, -3, 0, -3, 6, 7, 6}, {72, 30, -3, 7, -2, 5, 5, 5}});
        part(root, "left_leg", 3, 12, 0, 0.0f, 0.0f, 0.0f,
                new int[][]{{90, 17, -3, 0, -3, 6, 7, 6}, {92, 30, -2, 7, -2, 5, 5, 5}});
        return LayerDefinition.create(mesh, 128, 64);
    }

    public static LayerDefinition createBomberLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        part(root, "head", 0, -2, -3, 0.0f, 0.0f, 0.0f,
                new int[][]{{48, 0, -4, -7, -4, 8, 8, 8}, {0, 55, -4, -1, -6, 8, 3, 4}, {70, 55, -4, -6, -5, 8, 2, 1}});
        part(root, "hat", 0, 0, 0, 0.0f, 0.0f, 0.0f);
        part(root, "body", 0, 0, 0, 0.0f, 0.0f, 0.0f,
                new int[][]{{0, 0, -8, -3, -4, 16, 9, 8}, {48, 32, -5, 6, -3, 10, 5, 6}, {80, 32, -6, 10, -4, 12, 3, 8}, {24, 55, -3, 13, -4, 6, 5, 1}, {78, 45, -5, -5, -2, 10, 3, 5}});
        PartDefinition rightArm = part(root, "right_arm", -8, 1, 0, 0.0f, 0.0f, 0.0f,
                new int[][]{{0, 17, -5, -4, -3, 5, 9, 6}, {44, 17, -4, 5, -2, 4, 8, 5}, {52, 45, -5, 10, -3, 6, 2, 7}});
        part(root, "left_arm", 8, 1, 0, 0.0f, 0.0f, 0.0f,
                new int[][]{{22, 17, 0, -4, -3, 5, 9, 6}, {62, 17, 0, 5, -2, 4, 8, 5}, {80, 17, -1, -6, -4, 7, 5, 8}});
        part(root, "right_leg", -3, 12, 0, 0.0f, 0.0f, 0.0f,
                new int[][]{{0, 32, -3, 0, -3, 6, 7, 6}, {0, 45, -3, 7, -2, 5, 5, 5}});
        part(root, "left_leg", 3, 12, 0, 0.0f, 0.0f, 0.0f,
                new int[][]{{24, 32, -3, 0, -3, 6, 7, 6}, {20, 45, -2, 7, -2, 5, 5, 5}});
        part(rightArm, "bomb", -2, 13, -2, 0.0f, 0.0f, 0.0f,
                new int[][]{{80, 0, -3, -3, -7, 6, 6, 10}, {38, 55, -2, -2, -9, 4, 4, 2}, {50, 55, -3, -1, 3, 6, 2, 4}, {40, 45, -1, -3, 3, 2, 6, 4}});
        return LayerDefinition.create(mesh, 128, 64);
    }

    public static LayerDefinition createBehemothLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        part(root, "head", 0, -2, -3, 0.0f, 0.0f, 0.0f,
                new int[][]{{92, 0, -4, -7, -4, 8, 8, 8}, {30, 61, -4, -1, -6, 8, 3, 4}, {100, 61, -4, -6, -5, 8, 2, 1}});
        part(root, "hat", 0, 0, 0, 0.0f, 0.0f, 0.0f);
        part(root, "body", 0, 0, 0, 0.0f, 0.0f, 0.0f,
                new int[][]{{44, 0, -8, -3, -4, 16, 9, 8}, {78, 37, -5, 6, -3, 10, 5, 6}, {0, 50, -6, 10, -4, 12, 3, 8}, {54, 61, -3, 13, -4, 6, 5, 1}, {0, 61, -5, -5, -2, 10, 3, 5}});
        PartDefinition rightArm = part(root, "right_arm", -8, 1, 0, 0.0f, 0.0f, 0.0f,
                new int[][]{{0, 22, -5, -4, -3, 5, 9, 6}, {74, 22, -4, 5, -2, 4, 8, 5}, {80, 50, -5, 10, -3, 6, 2, 7}});
        part(root, "left_arm", 8, 1, 0, 0.0f, 0.0f, 0.0f,
                new int[][]{{22, 22, 0, -4, -3, 5, 9, 6}, {92, 22, 0, 5, -2, 4, 8, 5}, {0, 37, -1, -6, -4, 7, 5, 8}});
        part(root, "right_leg", -3, 12, 0, 0.0f, 0.0f, 0.0f,
                new int[][]{{30, 37, -3, 0, -3, 6, 7, 6}, {40, 50, -3, 7, -2, 5, 5, 5}});
        part(root, "left_leg", 3, 12, 0, 0.0f, 0.0f, 0.0f,
                new int[][]{{54, 37, -3, 0, -3, 6, 7, 6}, {60, 50, -2, 7, -2, 5, 5, 5}});
        part(rightArm, "club", -2, 12, -1, 0.35f, 0.0f, 0.0f,
                new int[][]{{0, 0, -1, -1, -17, 2, 2, 20}, {44, 22, -3, -3, -25, 6, 6, 9}, {80, 61, -4, -1, -22, 8, 2, 2}, {68, 61, -2, -2, -27, 4, 4, 2}});
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void prepareMobModel(T entity, float limbSwing, float limbSwingAmount, float partialTick) {
        boolean aims = entity.isAggressive() && entity.getMainHandItem().is(Items.BOW);
        rightArmPose = aims ? ArmPose.BOW_AND_ARROW : entity.getMainHandItem().isEmpty() ? ArmPose.EMPTY : ArmPose.ITEM;
        leftArmPose = ArmPose.EMPTY;
        super.prepareMobModel(entity, limbSwing, limbSwingAmount, partialTick);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount * 0.8f, ageInTicks, netHeadYaw, headPitch);
        // The usual animation puts everything where it is on a normal person
        head.y = -2;
        head.z = -3;
        rightArm.setPos(-SHOULDER, 1, 0);
        leftArm.setPos(SHOULDER, 1, 0);
        rightLeg.x = -HIP;
        leftLeg.x = HIP;
        rightArm.zRot += 0.08f;
        leftArm.zRot -= 0.08f;
        if (entity instanceof MutantBomberEntity && entity.isAggressive()) {
            rightArm.xRot = -2.4f + Mth.sin(ageInTicks * 0.6f) * 0.15f; // held up high while it runs
        }
    }
}
