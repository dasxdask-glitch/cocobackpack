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
        // Keep the humanoid parts for animation compatibility, but remove their vanilla cubes.
        for (String part : new String[]{"head", "hat", "right_arm", "left_arm", "right_leg", "left_leg"}) {
            root.addOrReplaceChild(part, CubeListBuilder.create(), PartPose.ZERO);
        }
        // Positive Z is behind the player's torso. Layered cubes form a rounded, voxel-style shell.
        CubeListBuilder body = CubeListBuilder.create()
            .texOffs(0, 0).addBox(-5.0F, 1.0F, 2.5F, 10.0F, 10.0F, 5.0F)
            .texOffs(0, 0).addBox(-6.0F, 3.0F, 3.5F, 12.0F, 6.0F, 5.0F)
            .texOffs(0, 0).addBox(-4.0F, 2.0F, 7.5F, 8.0F, 8.0F, 2.0F)
            .texOffs(48, 0).addBox(-4.0F, 3.0F, 9.5F, 8.0F, 6.0F, 1.0F)
            .texOffs(48, 0).addBox(-3.0F, 2.0F, 9.5F, 6.0F, 8.0F, 1.0F)
            .texOffs(0, 40).addBox(-5.0F, 0.0F, 4.0F, 10.0F, 2.0F, 4.0F)
            .texOffs(0, 40).addBox(-3.5F, -0.5F, -2.6F, 1.5F, 12.0F, 0.8F)
            .texOffs(0, 40).addBox(2.0F, -0.5F, -2.6F, 1.5F, 12.0F, 0.8F)
            .texOffs(0, 40).addBox(-3.5F, -0.5F, -2.6F, 1.5F, 1.0F, 5.5F)
            .texOffs(0, 40).addBox(2.0F, -0.5F, -2.6F, 1.5F, 1.0F, 5.5F)
            .texOffs(48, 40).addBox(-8.0F, 4.0F, 3.0F, 3.0F, 6.0F, 3.0F)
            .texOffs(48, 40).addBox(5.0F, 4.0F, 3.0F, 3.0F, 6.0F, 3.0F)
            .texOffs(0, 40).addBox(-8.0F, 3.0F, 3.0F, 3.0F, 1.0F, 3.0F)
            .texOffs(0, 40).addBox(5.0F, 3.0F, 3.0F, 3.0F, 1.0F, 3.0F)
            .texOffs(96, 0).addBox(-1.5F, 5.0F, 10.5F, 3.0F, 2.0F, 0.5F)
            .texOffs(0, 40).addBox(-2.0F, -2.0F, 5.0F, 4.0F, 2.0F, 3.0F);
        root.addOrReplaceChild("body", body, PartPose.ZERO);
        return new HumanoidModel<>(LayerDefinition.create(mesh, 128, 128).bakeRoot());
    }
}
