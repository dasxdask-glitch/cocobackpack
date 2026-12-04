package com.example.coconutbackpack;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class DiamondDrain {
    private static final String COUNT="DiamondDrainCount", READY="DiamondDrainReady", FX="DiamondDrainFx";
    private static long now(ServerPlayer p){return p.getServer().overworld().getGameTime();}
    private static boolean wears(ServerPlayer p){return p.isAlive()&&p.getItemBySlot(EquipmentSlot.HEAD).is(CoconutBackpackMod.DIAMOND_MASK.get());}
    static int count(ServerPlayer p){return wears(p)?p.getPersistentData().getInt(COUNT):0;}
    static int cooldown(ServerPlayer p){return (int)Math.max(0,p.getPersistentData().getLong(READY)-now(p));}
    static void token(ServerPlayer p,CompanionBee.Kind kind){
        if(!wears(p)||!kind.blue()||cooldown(p)>0)return;
        var tag=p.getPersistentData();
        int n=count(p)+1;
        if(n<30){tag.putInt(COUNT,n);return;}
        tag.putInt(COUNT,0);
        tag.putLong(READY,now(p)+900);
        tag.putLong(FX,now(p)+40);
        var level=p.serverLevel();
        int slowed=0;
        for(LivingEntity enemy:level.getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(10),
            e->e instanceof Enemy&&e.isAlive()&&!p.isAlliedTo(e)&&e.distanceToSqr(p)<=100)){
            enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,160,2));
            slowed++;
        }
        var bees=level.getEntitiesOfClass(CompanionBee.class,p.getBoundingBox().inflate(32),
            b->b.isAlive()&&b.ownedBy(p)&&b.kind().blue()&&b.distanceToSqr(p)<=1024);
        var gifted=EnumSet.noneOf(CompanionBee.Kind.class);
        for(CompanionBee b:bees)if(b.gifted())gifted.add(b.kind());
        int xp=5+2*bees.size()+3*gifted.size();
        p.giveExperiencePoints(xp);
        int target=10+3*bees.size(),grown=0;
        BlockPos origin=p.blockPosition();
        for(BlockPos pos:BlockPos.betweenClosed(origin.offset(-6,-2,-6),origin.offset(6,2,6))){
            if(!level.hasChunkAt(pos)||pos.distSqr(origin)>36)continue;
            var state=level.getBlockState(pos);
            if(state.getBlock() instanceof CropBlock crop&&!crop.isMaxAge(state)){
                crop.growCrops(level,pos,state);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER,pos.getX()+.5,pos.getY()+.8,pos.getZ()+.5,2,.15,.15,.15,0);
                if(++grown>=target)break;
            }
        }
        p.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(),SoundSource.PLAYERS,.75F,1.25F);
        p.displayClientMessage(Component.literal("Diamond Drain! +"+xp+" XP | "+grown+" crops grown | "+slowed+" enemies slowed"),true);
    }
    static void tick(ServerPlayer p){
        var tag=p.getPersistentData();
        if(!wears(p)){tag.putInt(COUNT,0);tag.remove(FX);return;}
        long remaining=tag.getLong(FX)-now(p);
        if(remaining<=0){tag.remove(FX);return;}
        int age=(int)(40-remaining);
        // Original short crystal cascade: layered chime, pling and amethyst notes.
        if(age==4)p.playNotifySound(SoundEvents.NOTE_BLOCK_PLING.value(),SoundSource.PLAYERS,.65F,1.5F);
        if(age==8)p.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.PLAYERS,.7F,1.45F);
        if(age==14)p.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(),SoundSource.PLAYERS,.6F,1.8F);
        if(age==20)p.playNotifySound(SoundEvents.NOTE_BLOCK_HARP.value(),SoundSource.PLAYERS,.5F,1.25F);
        if(age%4!=0)return;
        var level=p.serverLevel();
        Vec3 center=p.position().add(0,1.35,0);
        var cyan=new DustParticleOptions(new Vector3f(.28F,.87F,1F),1.5F);
        var white=new DustParticleOptions(new Vector3f(.91F,1F,1F),1.35F);
        double radius=2.8*(1-age/40.0)+.2;
        for(int i=0;i<16;i++){
            double a=i*Math.PI/8+age*.12;
            Vec3 v=center.add(radius*Math.cos(a),.25*Math.sin(a*2),radius*Math.sin(a));
            level.sendParticles(i%4==0?white:cyan,v.x,v.y,v.z,1,0,0,0,0);
        }
        // Expanding cyan ring marks the ten-block pulse.
        double pulse=.5+9.5*age/36.0;
        for(int i=0;i<24;i++){
            double a=i*Math.PI/12;
            level.sendParticles(cyan,p.getX()+pulse*Math.cos(a),p.getY()+.2,p.getZ()+pulse*Math.sin(a),1,0,0,0,0);
        }
        // Faceted diamond above the player, with a bright center.
        for(int i=0;i<4;i++){
            double a=i*Math.PI/2+age*.09;
            for(int j=0;j<4;j++){
                double f=j/4.0;
                double r=.65*(1-f);
                for(int sign:new int[]{-1,1})
                    level.sendParticles(white,center.x+r*Math.cos(a),center.y+1.6+sign*f*.8,center.z+r*Math.sin(a),1,0,0,0,0);
            }
        }
    }
}
