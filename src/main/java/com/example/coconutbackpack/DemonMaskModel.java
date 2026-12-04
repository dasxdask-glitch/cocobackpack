package com.example.coconutbackpack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.world.entity.LivingEntity;
public final class DemonMaskModel {
    public static HumanoidModel<LivingEntity> create(){
        MeshDefinition mesh=HumanoidModel.createMesh(CubeDeformation.NONE,0);
        PartDefinition root=mesh.getRoot();
        for(String part:new String[]{"hat","body","right_arm","left_arm","right_leg","left_leg"})
            root.addOrReplaceChild(part,CubeListBuilder.create(),PartPose.ZERO);
        CubeListBuilder b=CubeListBuilder.create()
            .texOffs(0,0).addBox(-4.65F,-8.7F,-4.65F,9.3F,9.2F,9.3F)
            .texOffs(40,0).addBox(-4.8F,-6.8F,-5.2F,9.6F,1.2F,1.0F)
            .texOffs(64,0).addBox(-3.9F,-5.5F,-5.25F,2.9F,1.0F,.5F)
            .texOffs(64,0).addBox(1F,-5.5F,-5.25F,2.9F,1.0F,.5F)
            .texOffs(40,16).addBox(-4.5F,-2.7F,-5F,9F,1.5F,.6F)
            .texOffs(40,0).addBox(-1.1F,-4.1F,-5.3F,2.2F,2.6F,.8F);
        for(int s:new int[]{-1,1}){
            b.texOffs(40,0).addBox(s<0?-5.7F:3.5F,-8.7F,-2.3F,2.2F,3F,4.6F);
            for(int i=0;i<5;i++){
                float w=2.3F-i*.38F;
                float x=s*(4.5F+i*.32F);
                b.texOffs(i<2?80:i<4?96:112,0).addBox(x-w/2,-8.6F-(i+1)*1.05F,-.4F-w/2,w,1.08F,w);
            }
        }
        root.addOrReplaceChild("head",b,PartPose.ZERO);
        return new HumanoidModel<>(LayerDefinition.create(mesh,128,128).bakeRoot());
    }
}
