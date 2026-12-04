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
        CubeListBuilder b=CubeListBuilder.create().texOffs(0,0).addBox(-4.6F,-8.25F,-4.6F,9.2F,8.5F,9.2F);
        disc(b,40,-8.65F,.55F,5.85F);
        disc(b,88,-9.1F,.45F,5.55F);
        for(int i=0;i<7;i++)disc(b,40,-9.1F-(i+1)*.43F,.43F,4.65F-i*.48F);
        // White open crown loops, visible in front of the cyan conical cap.
        for(int sign:new int[]{-1,1}){
            for(int i=0;i<16;i++){
                double a=i*Math.PI/8;
                float x=sign*1.65F+(float)Math.cos(a)*1.5F;
                float y=-12.25F+(float)Math.sin(a)*1.25F;
                b.texOffs(88,0).addBox(x-.33F,y-.25F,-3.15F,.66F,.50F,.85F);
            }
            for(int i=0;i<4;i++){
                float x=sign*(.65F+i*.66F);
                b.texOffs(88,0).addBox(x-.35F,-11.45F+i*.44F,-3.6F,.7F,.55F,.9F);
            }
        }
        for(int i=0;i<7;i++){
            float w=.42F+Math.min(i,6-i)*.37F;
            b.texOffs(88,0).addBox(-w/2,-15.15F+i*.34F,-2.8F,w,.37F,.95F);
        }
        root.addOrReplaceChild("head",b,PartPose.ZERO);
        return new HumanoidModel<>(LayerDefinition.create(mesh,128,64).bakeRoot());
    }
}
