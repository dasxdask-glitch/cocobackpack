package com.example.coconutbackpack;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.world.entity.LivingEntity;

public final class CoconutBackpackModel {
    private CoconutBackpackModel() {}

    public static HumanoidModel<LivingEntity> create() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        for (String part : new String[]{"head", "hat", "right_arm", "left_arm", "right_leg", "left_leg"}) {
            root.addOrReplaceChild(part, CubeListBuilder.create(), PartPose.ZERO);
        }
        // Brown 10x10x10 cube, one red and one blue side lamp, and a horizontal white rear bar.
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5.0F, 1.0F, 2.5F, 10.0F, 10.0F, 10.0F)
                .texOffs(48, 0).addBox(-6.0F, 4.5F, 5.5F, 1.0F, 3.0F, 4.0F)
                .texOffs(64, 0).addBox(5.0F, 4.5F, 5.5F, 1.0F, 3.0F, 4.0F)
                .texOffs(80, 0).addBox(-4.0F, 5.0F, 12.5F, 8.0F, 2.0F, 0.75F),
                PartPose.ZERO);
        return new HumanoidModel<>(LayerDefinition.create(mesh, 128, 128).bakeRoot());
    }
}
