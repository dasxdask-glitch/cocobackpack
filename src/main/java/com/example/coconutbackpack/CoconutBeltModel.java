package com.example.coconutbackpack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.world.entity.LivingEntity;
public final class CoconutBeltModel {
    public static HumanoidModel<LivingEntity> create(){
        MeshDefinition mesh=HumanoidModel.createMesh(CubeDeformation.NONE,0);
        PartDefinition root=mesh.getRoot();
        for(String part:new String[]{"head","hat","right_arm","left_arm","right_leg","left_leg"})
            root.addOrReplaceChild(part,CubeListBuilder.create(),PartPose.ZERO);
        root.addOrReplaceChild("body",CubeListBuilder.create()
            .texOffs(0,0).addBox(-5.3F,8.5F,-3.3F,10.6F,3.8F,6.6F)
            .texOffs(40,0).addBox(-1.6F,8.5F,-4.1F,3.2F,3.2F,1.1F)
            .texOffs(56,0).addBox(-6.3F,9,-2.1F,2.4F,3.2F,4.2F)
            .texOffs(56,0).addBox(3.9F,9,-2.1F,2.4F,3.2F,4.2F)
            .texOffs(56,16).addBox(-2,9,2.8F,4,3.2F,2.2F),PartPose.ZERO);
        return new HumanoidModel<>(LayerDefinition.create(mesh,128,64).bakeRoot());
    }
}
