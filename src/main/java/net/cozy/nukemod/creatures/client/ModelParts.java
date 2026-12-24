package net.cozy.nukemod.creatures.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Shortens the description of a model's shape. */
final class ModelParts {

    private ModelParts() {
    }

    /** Adds a part with cubes of {texture u, v, x, y, z, width, height, depth}, in pixels from the part's pivot. */
    static PartDefinition part(PartDefinition parent, String name, float x, float y, float z,
                               float xRot, float yRot, float zRot, int[]... cubes) {
        CubeListBuilder builder = CubeListBuilder.create();
        for (int[] c : cubes) builder.texOffs(c[0], c[1]).addBox(c[2], c[3], c[4], c[5], c[6], c[7]);
        return parent.addOrReplaceChild(name, builder, PartPose.offsetAndRotation(x, y, z, xRot, yRot, zRot));
    }
}
