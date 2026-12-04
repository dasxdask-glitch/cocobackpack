package com.example.coconutbackpack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.world.entity.LivingEntity;
public final class DiamondMaskModel {
    public static HumanoidModel<LivingEntity> create(){
        MeshDefinition mesh=HumanoidModel.createMesh(CubeDeformation.NONE,0);
        PartDefinition root=mesh.getRoot();
        for(String part:new String[]{"hat","body","right_arm","left_arm","right_leg","left_leg"})
            root.addOrReplaceChild(part,CubeListBuilder.create(),PartPose.ZERO);
        root.addOrReplaceChild("head",CubeListBuilder.create()
            .texOffs(0,0).addBox(-4.6F,-9,-4.6F,9.2F,9.4F,9.2F)
            .texOffs(40,0).addBox(-4.7F,-6.8F,-5.0F,9.4F,1.2F,0.65F)
            .texOffs(40,0).addBox(-4.7F,-2.9F,-5.0F,9.4F,1.0F,0.65F)
            .texOffs(64,0).addBox(-1.35F,-8.0F,-5.55F,2.7F,2.7F,1.2F)
            .texOffs(64,16).addBox(-5.3F,-7.8F,-3.3F,1.1F,6.6F,6.6F)
            .texOffs(64,16).addBox(4.2F,-7.8F,-3.3F,1.1F,6.6F,6.6F)
            .texOffs(90,0).addBox(-4.3F,-10.7F,-1.7F,1.6F,3.8F,3.4F)
            .texOffs(90,0).addBox(2.7F,-10.7F,-1.7F,1.6F,3.8F,3.4F)
            .texOffs(40,16).addBox(-0.7F,-2.9F,-5.25F,1.4F,3.1F,0.9F),PartPose.ZERO);
        return new HumanoidModel<>(LayerDefinition.create(mesh,128,128).bakeRoot());
    }
}
