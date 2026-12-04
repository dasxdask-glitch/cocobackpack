package com.example.coconutbackpack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.world.entity.LivingEntity;
public final class DiamondMaskModel {
    private static void disc(CubeListBuilder b,int u,float y,float h,float r){
        float s=r*.58F;
        b.texOffs(u,0).addBox(-r,y,-s,2*r,h,2*s);
        b.texOffs(u,0).addBox(-s,y,-r,2*s,h,r-s);
        b.texOffs(u,0).addBox(-s,y,s,2*s,h,r-s);
    }
    public static HumanoidModel<LivingEntity> create(){
        MeshDefinition mesh=HumanoidModel.createMesh(CubeDeformation.NONE,0);
        PartDefinition root=mesh.getRoot();
        for(String part:new String[]{"hat","body","right_arm","left_arm","right_leg","left_leg"})
            root.addOrReplaceChild(part,CubeListBuilder.create(),PartPose.ZERO);
        CubeListBuilder b=CubeListBuilder.create().texOffs(0,0).addBox(-4.6F,-8.7F,-4.6F,9.2F,9.2F,9.2F);
        disc(b,40,-9.5F,.95F,5.85F);
        disc(b,88,-10.25F,.75F,5.55F);
        for(int i=0;i<7;i++)disc(b,40,-10.25F-(i+1)*.75F,.75F,4.65F-i*.48F);
        // White open crown loops, visible in front of the cyan conical cap.
        for(int sign:new int[]{-1,1}){
            for(int i=0;i<16;i++){
                double a=i*Math.PI/8;
                float x=sign*1.65F+(float)Math.cos(a)*1.5F;
                float y=-15.9F+(float)Math.sin(a)*2.1F;
                b.texOffs(88,0).addBox(x-.33F,y-.33F,-3.15F,.66F,.66F,.85F);
            }
            for(int i=0;i<4;i++){
                float x=sign*(.65F+i*.66F);
                b.texOffs(88,0).addBox(x-.35F,-14.5F+i*.75F,-3.6F,.7F,.9F,.9F);
            }
        }
        for(int i=0;i<7;i++){
            float w=.42F+Math.min(i,6-i)*.37F;
            b.texOffs(88,0).addBox(-w/2,-20.4F+i*.58F,-2.8F,w,.61F,.95F);
        }
        root.addOrReplaceChild("head",b,PartPose.ZERO);
        return new HumanoidModel<>(LayerDefinition.create(mesh,128,64).bakeRoot());
    }
}
