package com.example.coconutbackpack;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import org.joml.Vector3f;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=CoconutBackpackMod.MODID)
public final class CoconutBeltEvents {
    static final int COMBO_PERCENT=25, COMBO_DURATION=600;
    private static final String COUNT="CoconutBeltCount", END="CoconutBeltEnd", READY="CoconutBeltReady", COMBO="CoconutBeltCombo";
    private static final Map<UUID,Catch> CATCHES=new HashMap<>();
    private record Catch(ResourceKey<Level> dimension, Vec3 point,long land,int caught){}
    private static long now(ServerPlayer p){return p.getServer().overworld().getGameTime();}
    private static boolean wears(ServerPlayer p){return p.isAlive()&&p.getItemBySlot(EquipmentSlot.LEGS).is(CoconutBackpackMod.COCONUT_BELT.get());}
    static int count(ServerPlayer p){return wears(p)?p.getPersistentData().getInt(COUNT):0;}
    static int active(ServerPlayer p){return wears(p)?(int)Math.max(0,p.getPersistentData().getLong(END)-now(p)):0;}
    static int cooldown(ServerPlayer p){return (int)Math.max(0,p.getPersistentData().getLong(READY)-Math.max(now(p),p.getPersistentData().getLong(END)));}
    static int combo(ServerPlayer p){
        var c=CATCHES.get(p.getUUID());
        if(c!=null&&wears(p))return -1-c.caught();
        return active(p)>0?p.getPersistentData().getInt(COMBO):0;
    }
    static int miningPercent(ServerPlayer p){return wears(p)?15+Math.max(0,combo(p))*COMBO_PERCENT:0;}
    static int fortune(ServerPlayer p){return active(p)>0&&combo(p)>=3?1:0;}
    static double flightBonus(ServerPlayer p){return active(p)>0?.15*Math.max(0,combo(p)):0;}
    static float damageReduction(ServerPlayer p){return active(p)>0?.10F*Math.max(0,combo(p)):0;}
    private static final UUID COMBO_SPEED=UUID.fromString("82a451c0-3012-47a2-8b2e-c75ae0f88103");
    private static void updateSpeed(ServerPlayer p){
        var attr=p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        if(attr==null)return;
        var existing=attr.getModifier(COMBO_SPEED);
        double bonus=active(p)>0?.10*Math.max(0,combo(p)):0;
        if(existing!=null&&(bonus==0||Math.abs(existing.getAmount()-bonus)>1e-6)){attr.removeModifier(COMBO_SPEED);existing=null;}
        if(existing==null&&bonus>0)attr.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(COMBO_SPEED,"Coconut Combo speed",bonus,net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.MULTIPLY_TOTAL));
    }
    private static Vec3 point(ServerPlayer p){
        var level=p.serverLevel();
        double angle=p.getRandom().nextDouble()*Math.PI*2;
        for(int i=0;i<8;i++){
            double a=angle+i*Math.PI/4;
            BlockPos origin=BlockPos.containing(p.getX()+3*Math.cos(a),p.getY(),p.getZ()+3*Math.sin(a));
            for(int dy=1;dy>=-2;dy--){
                BlockPos b=origin.offset(0,dy,0);
                if(level.getBlockState(b).getCollisionShape(level,b).isEmpty()&&level.getBlockState(b.above()).getCollisionShape(level,b.above()).isEmpty()
                    &&!level.getBlockState(b.below()).getCollisionShape(level,b.below()).isEmpty())
                    return Vec3.atBottomCenterOf(b);
            }
        }
        return p.position();
    }
    private static void next(ServerPlayer p,int caught){
        CATCHES.put(p.getUUID(),new Catch(p.serverLevel().dimension(),point(p),now(p)+80,caught));
        p.displayClientMessage(Component.literal("Coconut Belt: catch the falling coconut! "+caught+"/3"),true);
        p.playNotifySound(SoundEvents.NOTE_BLOCK_PLING.value(),SoundSource.PLAYERS,0.7F,1.2F+caught*0.2F);
    }
    static void token(ServerPlayer p){
        if(!wears(p)||active(p)>0||cooldown(p)>0||CATCHES.containsKey(p.getUUID()))return;
        int n=count(p)+1;
        p.getPersistentData().putInt(COUNT,n>=6?0:n);
        if(n>=6)next(p,0);
    }
    private static void finish(ServerPlayer p,int caught){
        CATCHES.remove(p.getUUID());
        long end=now(p)+(caught>0?COMBO_DURATION:0);
        p.getPersistentData().putLong(END,end);
        p.getPersistentData().putLong(READY,end+1200);
        p.getPersistentData().putInt(COMBO,caught);
        updateSpeed(p);
        if(caught>0)p.heal(caught*2.0F);
        p.displayClientMessage(Component.literal(caught>0?"Coconut Combo x"+caught+"! +"+(caught*COMBO_PERCENT)+"% mining and colorless bee damage, +"+(caught*10)+"% speed for 30s":"Coconut Combo missed!"),true);
        p.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(),SoundSource.PLAYERS,0.7F,caught>0?1.5F:0.7F);
    }
    private static void visual(ServerLevel level, Catch c,long t){
        Vec3 v=c.point();
        var gold=new DustParticleOptions(new Vector3f(1F,0.8F,0.35F),1.6F);
        var brown=new DustParticleOptions(new Vector3f(0.47F,0.25F,0.10F),1.6F);
        var white=new DustParticleOptions(new Vector3f(1F,0.94F,0.8F),1.1F);
        for(int i=0;i<12;i++){
            double a=i*Math.PI/6;
            level.sendParticles(gold,v.x+Math.cos(a),v.y+0.12,v.z+Math.sin(a),1,0,0,0,0);
        }
        double y=v.y+1+Math.max(0,c.land()-t)/20.0;
        for(int i=0;i<8;i++){
            double a=i*Math.PI/4;
            level.sendParticles(brown,v.x+Math.cos(a)*0.32,y+Math.sin(a)*0.32,v.z,1,0,0,0,0);
            level.sendParticles(brown,v.x,y+Math.sin(a)*0.32,v.z+Math.cos(a)*0.32,1,0,0,0,0);
        }
        level.sendParticles(white,v.x,y+0.25,v.z,1,0,0,0,0);
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent event){
        if(event.phase!=TickEvent.Phase.END||!(event.player instanceof ServerPlayer p))return;
        updateSpeed(p);
        Catch c=CATCHES.get(p.getUUID());
        if(!wears(p)){
            if(c!=null)finish(p,0);
            p.getPersistentData().putInt(COUNT,0);p.getPersistentData().putLong(END,0);return;
        }
        if(c==null)return;
        long t=now(p);
        if(!c.dimension().equals(p.serverLevel().dimension())){finish(p,0);return;}
        if(t>=c.land()){
            if(p.position().distanceToSqr(c.point())<=1.44){
                int caught=c.caught()+1;
                p.serverLevel().sendParticles(ParticleTypes.HAPPY_VILLAGER,c.point().x,c.point().y+1,c.point().z,5,0.3,0.2,0.3,0);
                if(caught>=3)finish(p,caught);else next(p,caught);
            }else finish(p,c.caught());
        }else if(t%5==0)visual(p.serverLevel(),c,t);
    }
    @SubscribeEvent public static void damage(LivingDamageEvent event){
        if(event.getEntity().level().isClientSide||event.getAmount()<=0)return;
        if(event.getEntity() instanceof ServerPlayer player)event.setAmount(event.getAmount()*(1-damageReduction(player)));
        if(event.getSource().getEntity() instanceof CompanionBee bee && bee.kind().color()==CompanionBee.Kind.Color.COLORLESS && BeeCompanionEvents.ownerOf(bee) instanceof ServerPlayer p&&active(p)>0)
            event.setAmount(event.getAmount()*(1+(COMBO_PERCENT/100F)*Math.max(0,combo(p))));
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p&&CATCHES.containsKey(p.getUUID()))finish(p,0);
    }
}
