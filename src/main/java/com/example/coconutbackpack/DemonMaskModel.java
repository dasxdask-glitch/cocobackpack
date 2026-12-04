package com.example.coconutbackpack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.world.entity.LivingEntity;
public final class DemonMaskModel {
    private static void disc(CubeListBuilder b,int u,int v,float y,float h,float r,float z){
        float s=r*.58F;
        b.texOffs(u,v).addBox(-r,y,z-s,2*r,h,2*s);
        b.texOffs(u,v).addBox(-s,y,z-r,2*s,h,r-s);
        b.texOffs(u,v).addBox(-s,y,z+s,2*s,h,r-s);
    }
    public static HumanoidModel<LivingEntity> create(){
        MeshDefinition mesh=HumanoidModel.createMesh(CubeDeformation.NONE,0);
        PartDefinition root=mesh.getRoot();
        for(String part:new String[]{"hat","body","right_arm","left_arm","right_leg","left_leg"})
            root.addOrReplaceChild(part,CubeListBuilder.create(),PartPose.ZERO);
        CubeListBuilder b=CubeListBuilder.create().texOffs(0,0).addBox(-4.6F,-8.25F,-4.6F,9.2F,8.5F,9.2F);
        disc(b,40,0,-8.45F,.65F,5.75F,0);
        disc(b,80,0,-9.15F,.7F,4.85F,0);
        for(int i=0;i<5;i++){
            float r=4.8F-i*.57F;
            disc(b,40,0,-9.15F-(i+1)*.52F,.52F,r,0);
        }
        // Large swept red horns, tapering outward to pointed tips.
        for(int sign:new int[]{-1,1})for(int i=0;i<10;i++){
            float w=2.9F-i*.26F;
            float x=sign*(4.4F+i*.55F);
            float y=-8.75F-i*.50F;
            b.texOffs(80,0).addBox(x-w/2,y,-w*.46F,w,.58F,w*.92F);
        }
        root.addOrReplaceChild("head",b,PartPose.ZERO);
        return new HumanoidModel<>(LayerDefinition.create(mesh,128,64).bakeRoot());
    }
}
