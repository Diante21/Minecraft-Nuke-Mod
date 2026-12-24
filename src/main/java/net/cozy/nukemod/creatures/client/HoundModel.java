package net.cozy.nukemod.creatures.client;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.creatures.MutantHoundEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.WolfModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** The wolf's shape, with a lowered head and a stiff tail. */
public class HoundModel extends HierarchicalModel<MutantHoundEntity> {

    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(NukeMod.MOD_ID, "mutant_hound"), "main");

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;

    public HoundModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.tail = root.getChild("tail");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
    }

    public static LayerDefinition createLayer() {
        return WolfModel.createBodyLayer();
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(MutantHoundEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        float stride = limbSwing * 0.6662f;
        rightHindLeg.xRot = Mth.cos(stride) * 1.4f * limbSwingAmount;
        leftHindLeg.xRot = Mth.cos(stride + Mth.PI) * 1.4f * limbSwingAmount;
        rightFrontLeg.xRot = Mth.cos(stride + Mth.PI) * 1.4f * limbSwingAmount;
        leftFrontLeg.xRot = Mth.cos(stride) * 1.4f * limbSwingAmount;

        // Head hangs low and snaps up when it has prey
        head.xRot = headPitch * Mth.DEG_TO_RAD + (entity.isAggressive() ? 0 : 0.35f);
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        tail.xRot = entity.isAggressive() ? 1.1f : 0.45f + Mth.sin(ageInTicks * 0.1f) * 0.05f;
        tail.yRot = Mth.cos(stride) * 0.3f * limbSwingAmount;
    }
}
