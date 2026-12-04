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
        CubeListBuilder b=CubeListBuilder.create()
            .texOffs(0,0).addBox(-4.65F,-9,-4.65F,9.3F,9.5F,9.3F)
            .texOffs(40,0).addBox(-4.8F,-6.9F,-5.05F,9.6F,1.15F,.8F)
            .texOffs(40,16).addBox(-4.8F,-2.85F,-5.05F,9.6F,1.05F,.8F)
            .texOffs(48,24).addBox(-.65F,-2.65F,-5.3F,1.3F,3.2F,.9F);
        for(int i=0;i<5;i++){
            float w=.55F+Math.min(i,4-i)*.85F;
            b.texOffs(64,0).addBox(-w/2,-8.8F+i*.6F,-5.9F,w,.63F,1.15F);
        }
        for(int s:new int[]{-1,1}){
            float x=s<0?-5.35F:4.15F;
            b.texOffs(64,16).addBox(x,-7.8F,-3.8F,1.2F,6.5F,7.4F);
            for(int i=0;i<4;i++){
                float w=1.6F-i*.27F;
                b.texOffs(90,0).addBox(s*(4.1F+i*.23F)-w/2,-8.8F-(i+1)*.85F,-1.7F,w,.88F,3.4F-i*.5F);
            }
        }
        root.addOrReplaceChild("head",b,PartPose.ZERO);
        return new HumanoidModel<>(LayerDefinition.create(mesh,128,128).bakeRoot());
    }
}
