package com.example.coconutbackpack;

import java.util.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.DustParticleOptions;
import org.joml.Vector3f;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=CoconutBackpackMod.MODID)
public final class BlueGearEvents {
    private static final String COUNT="BluePopCount", END="BluePopEnd", READY="BluePopReady";
    private static final Map<UUID,Bubble> BUBBLES=new HashMap<>();
    private static final Map<UUID,Long> BOOT_READY=new HashMap<>(), LUCK_END=new HashMap<>();
    private static final Map<UUID,Vec3> LAST=new HashMap<>();
    private static final UUID LUCK_ID=UUID.fromString("62a451c0-3012-47a2-8b2e-c75ae0f88110");
    private record Bubble(ResourceKey<Level> dimension, Vec3 point, long born, long expires) {}
    private static long now(ServerPlayer p){return p.getServer().overworld().getGameTime();}
    private static boolean mask(ServerPlayer p){return p.getItemBySlot(EquipmentSlot.HEAD).is(CoconutBackpackMod.DIAMOND_MASK.get());}
    private static boolean star(ServerPlayer p){return mask(p)&&p.getPersistentData().getLong(END)>now(p);}
    private static void ring(ServerLevel level, Vec3 v,double radius){
        var dust=new DustParticleOptions(new Vector3f(0.25F,0.75F,1F),1.8F);
        for(int i=0;i<12;i++){double a=i*Math.PI/6;level.sendParticles(dust,v.x+radius*Math.cos(a),v.y+0.55,v.z+radius*Math.sin(a),1,0,0,0,0);}
    }
    private static void slow(ServerPlayer p, double radius, int ticks, int amplifier) {
        for(LivingEntity e:p.serverLevel().getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(radius),
                e->e instanceof Enemy&&e.isAlive()&&!p.isAlliedTo(e)&&e.distanceToSqr(p)<=radius*radius)){
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,ticks,amplifier));
        }
    }
    private static void collect(ServerPlayer p,int amount){
        if(!mask(p))return;
        var tag=p.getPersistentData();
        long t=now(p);
        if(star(p)||tag.getLong(READY)>t)return;
        int n=Math.min(10,tag.getInt(COUNT)+amount);
        tag.putInt(COUNT,n);
        if(n==10){
            tag.putInt(COUNT,0);tag.putLong(END,t+300);tag.putLong(READY,t+1500);
            p.playNotifySound(SoundEvents.PLAYER_LEVELUP,SoundSource.PLAYERS,0.8F,1.4F);
            p.displayClientMessage(Component.literal("Diamond Mask: Pop Star! (15s)"),true);
        }else p.displayClientMessage(Component.literal("Diamond Mask: Pop Star "+n+"/10 bubbles"),true);
    }
    private static void luck(ServerPlayer p,boolean on){
        var attr=p.getAttribute(Attributes.LUCK);
        if(attr==null)return;
        if(on){if(attr.getModifier(LUCK_ID)==null)attr.addTransientModifier(new AttributeModifier(LUCK_ID,"Lucky Bee token",2,AttributeModifier.Operation.ADDITION));}
        else if(attr.getModifier(LUCK_ID)!=null)attr.removeModifier(LUCK_ID);
    }
    public static void recall(ServerPlayer p){LUCK_END.remove(p.getUUID());luck(p,false);}
    public static void beeBubble(ServerPlayer p, CompanionBee.Kind kind){
        int bubbles=1;
        switch(kind){
            case BUCKO -> slow(p,3,40,0);
            case BUBBLE -> slow(p,4,60,0);
            case FROSTY -> slow(p,4,80,1);
            case DIAMOND -> {p.heal(1);slow(p,3,60,0);}
            case TADPOLE -> {p.heal(2);slow(p,4,80,0);bubbles=2;}
            case BUOYANT -> {slow(p,6,100,0);bubbles=3;}
            case LUCKY -> {LUCK_END.put(p.getUUID(),now(p)+200);luck(p,true);p.displayClientMessage(Component.literal("Lucky Bee: Lucky Clover! +2 Luck for 10s"),true);return;}
            case MEDIC -> {p.heal(3);p.displayClientMessage(Component.literal("Medic Bee: First Aid! +1.5 hearts"),true);return;}
            case MINER -> {p.giveExperiencePoints(3);p.displayClientMessage(Component.literal("Miner Bee: XP Gem! +3 XP"),true);return;}
            default -> {return;}
        }
        ring(p.serverLevel(),p.position(),kind==CompanionBee.Kind.BUOYANT?3:1.5);
        String ability=switch(kind){
            case BUCKO -> "Cool Breeze";
            case BUBBLE -> "Bubble Pop";
            case FROSTY -> "Frost Burst";
            case DIAMOND -> "Diamond Splash";
            case TADPOLE -> "Bubble Heal";
            case BUOYANT -> "Balloon Pop";
            default -> "Bubble";
        };
        collect(p,bubbles);
        p.displayClientMessage(Component.literal(kind.label+": "+ability+" | "+bubbles+" bubble charge"),true);
    }
    private static void bubble(ServerPlayer p,Vec3 v){
        long t=now(p);
        BUBBLES.putIfAbsent(p.getUUID(),new Bubble(p.serverLevel().dimension(),v,t,t+160));
    }
    public static void wave(ServerPlayer p){
        ServerLevel level=p.serverLevel();
        Vec3 origin=p.position().add(0,0.8,0);
        Vec3 direction=Vec3.directionFromRotation(0,p.getYRot());
        for(int i=1;i<=5;i++){
            Vec3 v=origin.add(direction.scale(i));
            level.sendParticles(ParticleTypes.SPLASH,v.x,v.y,v.z,6,0.35,0.2,0.35,0.05);
        }
        for(LivingEntity e:level.getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(5),e->e instanceof Enemy&&e.isAlive()&&!p.isAlliedTo(e))){
            Vec3 offset=e.position().subtract(p.position());
            if(offset.lengthSqr()>25||offset.lengthSqr()<0.01||offset.normalize().dot(direction)<0.6||!p.hasLineOfSight(e))continue;
            e.hurt(p.damageSources().playerAttack(p),2F);
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,60,0));
        }
        bubble(p,p.position().add(direction.scale(1.5)));
        p.playNotifySound(SoundEvents.PLAYER_SPLASH,SoundSource.PLAYERS,0.8F,1.2F);
        p.displayClientMessage(Component.literal("Tide Popper: Tide Surge!"),true);
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent event){
        if(event.phase!=TickEvent.Phase.END||!(event.player instanceof ServerPlayer p))return;
        UUID id=p.getUUID();long t=now(p);
        if(!p.isAlive()){BUBBLES.remove(id);LAST.remove(id);recall(p);return;}
        if(LUCK_END.getOrDefault(id,0L)<=t)recall(p);
        if(mask(p)&&p.isUnderWater())p.setAirSupply(p.getMaxAirSupply());
        if(!mask(p)){p.getPersistentData().putInt(COUNT,0);p.getPersistentData().putLong(END,0);}
        if(star(p)&&t%20==0){ring(p.serverLevel(),p.position(),3);slow(p,3,30,0);}
        Vec3 prior=LAST.put(id,p.position());
        if(p.getItemBySlot(EquipmentSlot.FEET).is(CoconutBackpackMod.BUBBLE_BOOTS.get())&&prior!=null
                &&prior.distanceToSqr(p.position())>0.005&&t>=BOOT_READY.getOrDefault(id,0L)){
            bubble(p,p.position());BOOT_READY.put(id,t+160);
        }
        Bubble b=BUBBLES.get(id);
        if(b==null)return;
        if(!b.dimension().equals(p.serverLevel().dimension())||t>=b.expires()){BUBBLES.remove(id);return;}
        if(t-b.born()>=10&&p.position().distanceToSqr(b.point())<=1){
            BUBBLES.remove(id);slow(p,3,40,0);collect(p,1);
            p.playNotifySound(SoundEvents.NOTE_BLOCK_PLING.value(),SoundSource.PLAYERS,0.5F,1.6F);
        }else if(t%5==0)ring(p.serverLevel(),b.point(),0.55);
    }
    @SubscribeEvent public static void damage(LivingDamageEvent e){
        if(e.getEntity().level().isClientSide||e.getAmount()<=0)return;
        Entity attacker=e.getSource().getEntity();
        if(attacker instanceof ServerPlayer p){
            float mult=1;
            if(e.getEntity().hasEffect(MobEffects.MOVEMENT_SLOWDOWN)){
                if(star(p))mult*=1.15F;
                if(e.getSource().getDirectEntity()==p&&p.getMainHandItem().is(CoconutBackpackMod.TIDE_POPPER.get()))mult*=1.5F;
            }
            e.setAmount(e.getAmount()*mult);
        }else if(BeeCompanionEvents.ownerOf(attacker) instanceof ServerPlayer p&&mask(p)){
            e.setAmount(e.getAmount()*1.15F*(star(p)?1.2F:1F));
        }
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){
        UUID id=e.getEntity().getUUID();BUBBLES.remove(id);BOOT_READY.remove(id);LAST.remove(id);
        if(e.getEntity() instanceof ServerPlayer p)recall(p);
    }
}
