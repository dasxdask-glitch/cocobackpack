package com.example.coconutbackpack;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.world.entity.LivingEntity;

public final class DemonMaskModel {
    private DemonMaskModel() {}

    public static HumanoidModel<LivingEntity> create() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        for (String part : new String[]{"hat", "body", "right_arm", "left_arm", "right_leg", "left_leg"}) {
            root.addOrReplaceChild(part, CubeListBuilder.create(), PartPose.ZERO);
        }
        root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5F, -8.5F, -4.5F, 9.0F, 9.0F, 9.0F)
                .texOffs(0, 0).addBox(-4.8F, -8.5F, -5.0F, 9.6F, 2.0F, 1.0F)
                .texOffs(48, 0).addBox(-3.7F, -5.3F, -4.8F, 2.7F, 1.4F, 0.5F)
                .texOffs(48, 0).addBox(1.0F, -5.3F, -4.8F, 2.7F, 1.4F, 0.5F)
                .texOffs(48, 0).addBox(-4.7F, -2.0F, -4.7F, 9.4F, 1.0F, 0.5F)
                .texOffs(48, 0).addBox(-4.7F, -2.0F, 4.3F, 9.4F, 1.0F, 0.5F)
                .texOffs(48, 0).addBox(-6.0F, -8.0F, -1.5F, 2.5F, 2.5F, 3.0F)
                .texOffs(48, 0).addBox(3.5F, -8.0F, -1.5F, 2.5F, 2.5F, 3.0F)
                .texOffs(80, 0).addBox(-6.5F, -11.0F, -1.2F, 2.4F, 4.0F, 2.4F)
                .texOffs(80, 0).addBox(4.1F, -11.0F, -1.2F, 2.4F, 4.0F, 2.4F)
                .texOffs(112, 0).addBox(-6.3F, -13.0F, -0.8F, 1.5F, 2.0F, 1.6F)
                .texOffs(112, 0).addBox(4.8F, -13.0F, -0.8F, 1.5F, 2.0F, 1.6F),
                PartPose.ZERO);
        return new HumanoidModel<>(LayerDefinition.create(mesh, 128, 128).bakeRoot());
    }
}
