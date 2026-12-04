package com.example.coconutbackpack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.world.entity.LivingEntity;
public final class CoconutBeltModel {
    // Layered cuboids form rounded coconut shells and stepped triangular fins.
    private static void coconut(CubeListBuilder b,float x,float y,float z,float r,boolean white){
        int u=white?48:24;
        for(int i=-3;i<=3;i++){
            float y0=y+i*r/3.5F;
            float half=(float)(r*Math.sqrt(1-Math.pow(i/3.8,2)));
            b.texOffs(u,0).addBox(x-half,y0-r/7,z-half,half*2,r/3.5F,half*2);
        }
        // Three white coconut marks on the front.
        b.texOffs(72,0).addBox(x-r*.48F,y-r*.42F,z-r-.12F,r*.32F,r*.35F,.18F);
        b.texOffs(72,0).addBox(x+r*.16F,y-r*.42F,z-r-.12F,r*.32F,r*.35F,.18F);
        b.texOffs(72,0).addBox(x-r*.16F,y+r*.11F,z-r-.12F,r*.36F,r*.32F,.18F);
    }
    private static void fin(CubeListBuilder b,float x,float y,float z,float width,float height,boolean red,boolean left){
        int u=red?88:104;
        for(int i=0;i<8;i++){
            float t=i/8F, w=width*(1-t);
            float xx=left?x-w:x;
            b.texOffs(u,0).addBox(xx,y+i*height/8F,z,w,height/8F+.02F,.6F);
        }
    }
    public static HumanoidModel<LivingEntity> create(){
        MeshDefinition mesh=HumanoidModel.createMesh(CubeDeformation.NONE,0);
        PartDefinition root=mesh.getRoot();
        for(String part:new String[]{"head","hat","right_arm","left_arm","right_leg","left_leg"})
            root.addOrReplaceChild(part,CubeListBuilder.create(),PartPose.ZERO);
        CubeListBuilder b=CubeListBuilder.create().texOffs(0,0).addBox(-5.1F,9.0F,-3.15F,10.2F,2.7F,6.3F);
        coconut(b,0,10.15F,-3.85F,2.2F,false);
        coconut(b,-3.75F,9.85F,-3.4F,1.65F,true);
        coconut(b,3.75F,9.85F,-3.4F,1.65F,true);
        coconut(b,-5.0F,9.8F,-1.7F,1.35F,false);
        coconut(b,5.0F,9.8F,-1.7F,1.35F,false);
        fin(b,-1.6F,7.3F,-5.0F,4.7F,3.0F,true,true);
        fin(b,4.1F,7.6F,-4.8F,2.8F,2.2F,true,false);
        fin(b,1.7F,10.3F,-5.7F,5.2F,2.7F,false,false);
        fin(b,-4.6F,9.8F,-4.9F,2.6F,2.1F,false,true);
        root.addOrReplaceChild("body",b,PartPose.ZERO);
        return new HumanoidModel<>(LayerDefinition.create(mesh,128,64).bakeRoot());
    }
}
