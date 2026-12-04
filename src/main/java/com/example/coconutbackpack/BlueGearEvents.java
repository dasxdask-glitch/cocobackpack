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
    static final int POP_DURATION=400;
    private static final UUID POP_SPEED=UUID.fromString("62a451c0-3012-47a2-8b2e-c75ae0f88111");
    private static final String COUNT="BluePopTokenCount", END="BluePopEnd", READY="BluePopReady";
    private static final Map<UUID,Bubble> BUBBLES=new HashMap<>();
    private static final Map<UUID,Long> BOOT_READY=new HashMap<>(), LUCK_END=new HashMap<>();
    private static final Map<UUID,Vec3> LAST=new HashMap<>();
    private static final UUID LUCK_ID=UUID.fromString("62a451c0-3012-47a2-8b2e-c75ae0f88110");
    private static final Map<UUID,Wave> WAVES=new HashMap<>();
    private record Wave(ResourceKey<Level> dimension, Vec3 origin, double yaw, long start) {}
    private record Bubble(ResourceKey<Level> dimension, Vec3 point, long born, long expires) {}
    private static long now(ServerPlayer p){return p.getServer().overworld().getGameTime();}
    private static boolean mask(ServerPlayer p){return p.getItemBySlot(EquipmentSlot.HEAD).is(CoconutBackpackMod.DIAMOND_MASK.get());}
    private static boolean star(ServerPlayer p){return p.isAlive()&&mask(p)&&p.getPersistentData().getLong(END)>now(p);}
    static int miningPercent(ServerPlayer p){return star(p)?50:0;}
    static boolean blueSpeed(ServerPlayer p){return star(p);}
    private static void updatePopSpeed(ServerPlayer p,boolean enabled){
        var attr=p.getAttribute(Attributes.MOVEMENT_SPEED);
        if(attr==null)return;
        if(enabled){if(attr.getModifier(POP_SPEED)==null)attr.addTransientModifier(new AttributeModifier(POP_SPEED,"Pop Star speed",.50,AttributeModifier.Operation.MULTIPLY_TOTAL));}
        else if(attr.getModifier(POP_SPEED)!=null)attr.removeModifier(POP_SPEED);
    }
    private static void ring(ServerLevel level, Vec3 v,double radius){
        var dust=new DustParticleOptions(new Vector3f(0.25F,0.75F,1F),1.8F);
        for(int i=0;i<12;i++){double a=i*Math.PI/6;level.sendParticles(dust,v.x+radius*Math.cos(a),v.y+0.55,v.z+radius*Math.sin(a),1,0,0,0,0);}
    }
    private static void dot(ServerLevel level, Vec3 pos, float r,float g,float b,float size){
        level.sendParticles(new DustParticleOptions(new Vector3f(r,g,b),size),pos.x,pos.y,pos.z,1,0,0,0,0);
    }
    public static void bubbleVisual(ServerLevel level, Vec3 v,long t,double radius){
        double phase=t*0.08;
        Vec3 center=v.add(0,0.85+Math.sin(phase)*0.12,0);
        for(int i=0;i<12;i++){
            double ang=i*Math.PI/6;
            Vec3 pt=center.add(radius*Math.cos(ang)*Math.cos(phase),radius*Math.sin(ang),radius*Math.cos(ang)*Math.sin(phase));
            dot(level,pt,0.2F,0.75F,1F,1.3F);
        }
        for(int i=0;i<8;i++){
            double ang=i*Math.PI/4;
            dot(level,center.add(radius*Math.cos(ang),0,radius*Math.sin(ang)),0.5F,0.95F,1F,1.1F);
        }
        dot(level,center.add(-radius*0.3,radius*0.65,0),0.9F,1F,1F,1.6F);
    }
    // Original sixteen-step note-block motif, unrelated to any existing soundtrack.
    private static final int[] POP_NOTES={0,4,7,9,7,2,4,9,5,7,12,9,4,2,7,0};
    private static final int[] POP_LOW={-12,-8,-7,-5};
    private static float popPitch(int note){return (float)Math.pow(2.0,note/12.0);}
    private static void popMusic(ServerPlayer p,int elapsed){
        if(elapsed<1 || (elapsed-1)%5!=0)return;
        int step=(elapsed-1)/5;
        int note=POP_NOTES[step%POP_NOTES.length];
        p.playNotifySound(SoundEvents.NOTE_BLOCK_HARP.value(),SoundSource.PLAYERS,.42F,popPitch(note));
        if(step%2==0)p.playNotifySound(SoundEvents.NOTE_BLOCK_BASS.value(),SoundSource.PLAYERS,.40F,popPitch(POP_LOW[(step/4)%4]));
        if(step%4==0)p.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(),SoundSource.PLAYERS,.28F,popPitch(note));
        if(step%4==3)p.playNotifySound(SoundEvents.NOTE_BLOCK_PLING.value(),SoundSource.PLAYERS,.25F,popPitch(note));
        if(step%2==1)p.playNotifySound(SoundEvents.NOTE_BLOCK_HAT.value(),SoundSource.PLAYERS,.16F,1.3F);
    }
    private static void popStar(ServerPlayer p,long t,int elapsed){
        ServerLevel level=p.serverLevel();
        double pulse=1+.09*Math.sin(elapsed*Math.PI/5);
        double turn=elapsed*.045;
        Vec3 center=p.position().add(0,3.05+.12*Math.sin(elapsed*.12),0);
        // Upright, gently rotating star with a bright outer edge and a luminous center.
        Vec3 horizontal=new Vec3(Math.cos(turn),0,Math.sin(turn));
        for(int i=0;i<10;i++){
            double a=Math.PI/2+i*Math.PI/5;
            double b=Math.PI/2+(i+1)*Math.PI/5;
            double r=(i%2==0?1.12:.49)*pulse;
            double s=(i%2==0?.49:1.12)*pulse;
            Vec3 from=center.add(horizontal.scale(Math.cos(a)*r)).add(0,Math.sin(a)*r,0);
            Vec3 to=center.add(horizontal.scale(Math.cos(b)*s)).add(0,Math.sin(b)*s,0);
            for(int j=0;j<3;j++){
                Vec3 pos=from.lerp(to,j/3.0);
                if(j==0)dot(level,pos,.92F,1F,1F,1.8F);
                else dot(level,pos,.15F,.72F,1F,1.6F);
            }
        }
        dot(level,center,.8F,1F,1F,2.1F);
        for(int i=0;i<3;i++){
            double a=turn*1.7+i*Math.PI*2/3;
            Vec3 v=p.position().add(1.7*Math.cos(a),1.1+.35*Math.sin(a),1.7*Math.sin(a));
            for(int j=0;j<6;j++){
                double b=j*Math.PI/3;
                dot(level,v.add(.30*Math.cos(b)*Math.cos(turn),.30*Math.sin(b),.30*Math.cos(b)*Math.sin(turn)),.45F,.94F,1F,1.15F);
            }
            dot(level,v.add(-.09,.17,0),1F,1F,1F,1.2F);
        }
        // One lightweight ripple per beat, expanding outwards in successive frames.
        double radius=.6+2.2*(elapsed%20)/20.0;
        for(int i=0;i<12;i++){
            double a=i*Math.PI/6;
            dot(level,p.position().add(radius*Math.cos(a),.12,radius*Math.sin(a)),.28F,.8F,1F,1.2F);
        }
    }
    private static void slow(ServerPlayer p, double radius, int ticks, int amplifier) {
        for(LivingEntity e:p.serverLevel().getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(radius),
                e->e instanceof Enemy&&e.isAlive()&&!p.isAlliedTo(e)&&e.distanceToSqr(p)<=radius*radius)){
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,ticks,amplifier));
        }
    }
    static int popCount(ServerPlayer p){return mask(p)?p.getPersistentData().getInt(COUNT):0;}
    static int popActive(ServerPlayer p){return star(p)?(int)Math.max(0,p.getPersistentData().getLong(END)-now(p)):0;}
    static int popCooldown(ServerPlayer p){return (int)Math.max(0,p.getPersistentData().getLong(READY)-Math.max(now(p),p.getPersistentData().getLong(END)));}
    static void token(ServerPlayer p, CompanionBee.Kind kind){
        if(!kind.blue()||!p.isAlive())return;
        if(!mask(p))return;
        var tag=p.getPersistentData();
        long t=now(p);
        if(star(p)||tag.getLong(READY)>t)return;
        int n=Math.min(20,tag.getInt(COUNT)+1);
        tag.putInt(COUNT,n);
        if(n==20){
            tag.putInt(COUNT,0);tag.putLong(END,t+POP_DURATION);tag.putLong(READY,t+POP_DURATION+3600);
            p.playNotifySound(SoundEvents.PLAYER_LEVELUP,SoundSource.PLAYERS,0.8F,1.4F);
            p.displayClientMessage(Component.literal("Diamond Mask: Pop Star! (20s)"),true);
        }else p.displayClientMessage(Component.literal("Diamond Mask: Pop Star "+n+"/20 blue tokens"),true);
    }
    private static void luck(ServerPlayer p,boolean on){
        var attr=p.getAttribute(Attributes.LUCK);
        if(attr==null)return;
        if(on){if(attr.getModifier(LUCK_ID)==null)attr.addTransientModifier(new AttributeModifier(LUCK_ID,"Baby Bee token",2,AttributeModifier.Operation.ADDITION));}
        else if(attr.getModifier(LUCK_ID)!=null)attr.removeModifier(LUCK_ID);
    }
    public static void recall(ServerPlayer p){LUCK_END.remove(p.getUUID());luck(p,false);}
    public static void beeBubble(ServerPlayer p, CompanionBee.Kind kind){
        int bubbles=1;
        switch(kind){
            case BUCKO, COOL, COBALT -> slow(p,3,40,0);
            case BUBBLE -> slow(p,4,60,0);
            case FROSTY -> slow(p,4,80,1);
            case DIAMOND -> {p.heal(1);slow(p,3,60,0);}
            case TADPOLE -> {p.heal(2);slow(p,4,80,0);bubbles=2;}
            case BUOYANT -> {slow(p,6,100,0);bubbles=3;}
            case BABY -> {LUCK_END.put(p.getUUID(),now(p)+200);luck(p,true);p.displayClientMessage(Component.literal("Baby Bee: Lucky Clover! +2 Luck for 10s"),true);return;}
            case PUPPY -> {p.heal(3);p.displayClientMessage(Component.literal("Puppy Bee: First Aid! +1.5 hearts"),true);return;}
            case FESTIVE -> {p.giveExperiencePoints(3);p.displayClientMessage(Component.literal("Festive Bee: XP Gem! +3 XP"),true);return;}
            default -> {return;}
        }
        ring(p.serverLevel(),p.position(),kind==CompanionBee.Kind.BUOYANT?3:1.5);
        for(int i=0;i<bubbles;i++){
            double angle=i*Math.PI*2/bubbles;
            bubbleVisual(p.serverLevel(),p.position().add(Math.cos(angle)*1.4,0,Math.sin(angle)*1.4),now(p),0.45);
        }
        p.playNotifySound(SoundEvents.PLAYER_SPLASH,SoundSource.PLAYERS,0.5F,1.5F);
        String ability=switch(kind){
            case BUCKO, COOL, COBALT -> "Cool Breeze";
            case BUBBLE -> "Bubble Pop";
            case FROSTY -> "Frost Burst";
            case DIAMOND -> "Diamond Splash";
            case TADPOLE -> "Bubble Heal";
            case BUOYANT -> "Balloon Pop";
            default -> "Bubble";
        };
        p.displayClientMessage(Component.literal(kind.label+": "+ability+" | "+bubbles+" bubbles"),true);
    }
    private static void bubble(ServerPlayer p,Vec3 v){
        long t=now(p);
        BUBBLES.putIfAbsent(p.getUUID(),new Bubble(p.serverLevel().dimension(),v,t,t+160));
    }
    public static void wave(ServerPlayer p){
        ServerLevel level=p.serverLevel();
        Vec3 origin=p.position().add(0,0.8,0);
        Vec3 direction=Vec3.directionFromRotation(0,p.getYRot());
        WAVES.put(p.getUUID(),new Wave(level.dimension(),origin,Math.toRadians(p.getYRot()),now(p)));
        for(LivingEntity e:level.getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(5),e->e instanceof Enemy&&e.isAlive()&&!p.isAlliedTo(e))){
            Vec3 offset=e.position().subtract(p.position());
            if(offset.lengthSqr()>25||offset.lengthSqr()<0.01||offset.normalize().dot(direction)<0.6||!p.hasLineOfSight(e))continue;
            e.hurt(p.damageSources().playerAttack(p),1.5F);
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,60,0));
        }
        bubble(p,p.position().add(direction.scale(1.5)));
        p.playNotifySound(SoundEvents.PLAYER_SPLASH,SoundSource.PLAYERS,0.8F,1.2F);
        p.displayClientMessage(Component.literal("Tide Popper: Tide Surge!"),true);
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent event){
        if(event.phase!=TickEvent.Phase.END||!(event.player instanceof ServerPlayer p))return;
        UUID id=p.getUUID();long t=now(p);
        if(!p.isAlive()){updatePopSpeed(p,false);p.getPersistentData().putLong(END,0);BUBBLES.remove(id);LAST.remove(id);WAVES.remove(id);recall(p);return;}
        Wave wave=WAVES.get(id);
        if(wave!=null){
            long age=t-wave.start();
            if(age>20||!wave.dimension().equals(p.serverLevel().dimension()))WAVES.remove(id);
            else if(age%2==0){
                double radius=age/4.0;
                for(int i=0;i<=12;i++){
                    double a=wave.yaw()+Math.toRadians(-50+i*100.0/12);
                    Vec3 pt=wave.origin().add(-Math.sin(a)*radius,0.15*Math.sin(i*Math.PI/12),Math.cos(a)*radius);
                    dot(p.serverLevel(),pt,0.15F,0.65F,1F,1.6F);
                    if(i%3==0)dot(p.serverLevel(),pt.add(0,0.35,0),0.8F,1F,1F,1.3F);
                }
            }
        }
        if(LUCK_END.getOrDefault(id,0L)<=t)recall(p);
        if(mask(p)&&p.isUnderWater())p.setAirSupply(p.getMaxAirSupply());
        DiamondDrain.tick(p);
        if(!mask(p)){p.getPersistentData().putInt(COUNT,0);p.getPersistentData().putLong(END,0);}
        updatePopSpeed(p,star(p));
        if(star(p)){int elapsed=POP_DURATION-popActive(p);popMusic(p,elapsed);if(elapsed%5==1)popStar(p,t,elapsed);if(t%20==0)slow(p,3,30,0);}
        Vec3 prior=LAST.put(id,p.position());
        if(p.getItemBySlot(EquipmentSlot.FEET).is(CoconutBackpackMod.BUBBLE_BOOTS.get())&&prior!=null
                &&prior.distanceToSqr(p.position())>0.005&&t>=BOOT_READY.getOrDefault(id,0L)){
            bubble(p,p.position());BOOT_READY.put(id,t+80);
        }
        Bubble b=BUBBLES.get(id);
        if(b==null)return;
        if(!b.dimension().equals(p.serverLevel().dimension())||t>=b.expires()){BUBBLES.remove(id);return;}
        if(t-b.born()>=10&&p.position().distanceToSqr(b.point())<=1){
            BUBBLES.remove(id);if(p.getItemBySlot(EquipmentSlot.FEET).is(CoconutBackpackMod.BUBBLE_BOOTS.get())){slow(p,5,80,1);ring(p.serverLevel(),p.position(),5);}else slow(p,3,40,0);
            p.playNotifySound(SoundEvents.NOTE_BLOCK_PLING.value(),SoundSource.PLAYERS,0.5F,1.6F);
        }else if(t%8==0)bubbleVisual(p.serverLevel(),b.point(),t,0.48);
    }
    @SubscribeEvent public static void damage(LivingDamageEvent e){
        if(e.getEntity().level().isClientSide||e.getAmount()<=0)return;
        Entity attacker=e.getSource().getEntity();
        if(attacker instanceof ServerPlayer p){
            float mult=1;
            if(e.getEntity().hasEffect(MobEffects.MOVEMENT_SLOWDOWN)){
                if(star(p))mult*=1.05F;
                if(e.getSource().getDirectEntity()==p&&p.getMainHandItem().is(CoconutBackpackMod.TIDE_POPPER.get()))mult*=1.85F;
            }
            e.setAmount(e.getAmount()*mult);
        }else if(attacker instanceof CompanionBee bee&&bee.kind().blue()&&BeeCompanionEvents.ownerOf(bee) instanceof ServerPlayer p){
            float bonus=mask(p)?1.15F*(star(p)?1.10F:1F):1F;
            if(p.getItemBySlot(EquipmentSlot.FEET).is(CoconutBackpackMod.BUBBLE_BOOTS.get())&&e.getEntity().hasEffect(MobEffects.MOVEMENT_SLOWDOWN))bonus*=1.10F;
            e.setAmount(e.getAmount()*bonus);
        }
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){
        UUID id=e.getEntity().getUUID();BUBBLES.remove(id);BOOT_READY.remove(id);LAST.remove(id);WAVES.remove(id);
        if(e.getEntity() instanceof ServerPlayer p){recall(p);updatePopSpeed(p,false);}
    }
}
