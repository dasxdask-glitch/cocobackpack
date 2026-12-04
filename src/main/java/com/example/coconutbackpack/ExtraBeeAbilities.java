package com.example.coconutbackpack;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=CoconutBackpackMod.MODID)
public final class ExtraBeeAbilities {
    private static final Map<UUID,EnumMap<CompanionBee.Kind,Long>> ACTIVE=new HashMap<>();
    private static final UUID HASTY=UUID.fromString("72a451c0-3012-47a2-8b2e-c75ae0f88101");
    private static final UUID NINJA=UUID.fromString("72a451c0-3012-47a2-8b2e-c75ae0f88102");
    private static final UUID VECTOR=UUID.fromString("72a451c0-3012-47a2-8b2e-c75ae0f88103");
    private static final UUID GUARD=UUID.fromString("72a451c0-3012-47a2-8b2e-c75ae0f88104");
    private static final UUID G_SPEED=UUID.fromString("72a451c0-3012-47a2-8b2e-c75ae0f88105");
    private static final UUID G_NINJA=UUID.fromString("72a451c0-3012-47a2-8b2e-c75ae0f88106");
    private static final UUID G_ARMOR=UUID.fromString("72a451c0-3012-47a2-8b2e-c75ae0f88107");
    private static final UUID G_TOUGH=UUID.fromString("72a451c0-3012-47a2-8b2e-c75ae0f88108");
    private static final UUID G_LUCK=UUID.fromString("72a451c0-3012-47a2-8b2e-c75ae0f88109");

    static String bonusLabel(CompanionBee.Kind k){
        return switch(k){
            case HASTY -> "+3% running speed";
            case LOOKER -> "+5% projectile damage";
            case STUBBORN -> "+1 armor";
            case BOMBER -> "5% explosion damage reduction";
            case CARPENTER -> "+5% mining speed";
            case NINJA -> "+3% movement speed";
            case SHY -> "+1 luck";
            case VECTOR -> "+10% mining speed";
            case FUZZY -> "+5% mining speed";
            case PROSPECTOR -> "+1 Fortune on eligible vanilla ores";
            case COURIER -> "10% fall damage reduction";
            case GUARDIAN -> "+1 armor toughness";
            default -> "";
        };
    }
    private static long now(ServerPlayer p){return p.getServer().overworld().getGameTime();}
    private static boolean active(ServerPlayer p,CompanionBee.Kind kind){
        var m=ACTIVE.get(p.getUUID());
        return m!=null&&!BeeOwnershipData.get(p.serverLevel()).recalled(p.getUUID())&&m.getOrDefault(kind,0L)>now(p);
    }
    private static void start(ServerPlayer p,CompanionBee.Kind kind,int ticks){
        ACTIVE.computeIfAbsent(p.getUUID(),id->new EnumMap<>(CompanionBee.Kind.class)).put(kind,now(p)+ticks);
    }
    private static void mod(ServerPlayer p,Attribute a,UUID id,String label,double amount,AttributeModifier.Operation op,boolean on){
        var attr=p.getAttribute(a); if(attr==null)return;
        if(on){if(attr.getModifier(id)==null)attr.addTransientModifier(new AttributeModifier(id,label,amount,op));}
        else if(attr.getModifier(id)!=null)attr.removeModifier(id);
    }
    static void activate(ServerPlayer p,CompanionBee.Kind k){
        if(BeeOwnershipData.get(p.serverLevel()).recalled(p.getUUID()))return;
        String label=switch(k){
            case HASTY -> {start(p,k,200);yield "Haste Run! +15% speed for 10s";}
            case LOOKER -> {
                for(LivingEntity e:p.serverLevel().getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(12),e->e instanceof Enemy&&e.isAlive()&&e.distanceToSqr(p)<=144))
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING,200,0));
                yield "Scout Vision! Nearby monsters glow for 10s";
            }
            case STUBBORN -> {start(p,k,200);yield "Stand Firm! 15% damage reduction for 10s";}
            case BOMBER -> {
                for(LivingEntity e:p.serverLevel().getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(3),e->e instanceof Enemy&&e.isAlive()&&!p.isAlliedTo(e)&&e.distanceToSqr(p)<=9))
                    e.hurt(p.damageSources().magic(),3);
                p.serverLevel().sendParticles(ParticleTypes.POOF,p.getX(),p.getY()+0.5,p.getZ(),8,1,0.3,1,0.04);
                yield "Pollen Burst! Nearby monsters take 3 damage";
            }
            case CARPENTER -> {start(p,k,300);yield "Workshop! +30% mining speed for 15s";}
            case NINJA -> {start(p,k,200);yield "Swift Step! +20% speed for 10s";}
            case SHY -> {p.getFoodData().eat(3,0.3F);yield "Honey Snack! +3 food";}
            case VECTOR -> {start(p,k,300);yield "Triangulate! +30% mining speed and +10% movement for 15s";}
            case FUZZY -> {
                int grown=0;
                BlockPos origin=p.blockPosition();
                for(BlockPos pos:BlockPos.betweenClosed(origin.offset(-4,-2,-4),origin.offset(4,2,4))){
                    var state=p.serverLevel().getBlockState(pos);
                    if(state.getBlock() instanceof CropBlock crop && !crop.isMaxAge(state)){
                        crop.growCrops(p.serverLevel(),pos,state);grown++;
                        if(grown>=6)break;
                    }
                }
                yield "Pollination! "+grown+" crops grown";
            }
            case PROSPECTOR -> {start(p,k,300);yield "Fortune Gem! +1 Fortune on ores for 15s";}
            case COURIER -> {start(p,k,300);yield "Feather Step! Half fall damage for 15s";}
            case GUARDIAN -> {start(p,k,240);yield "Guardian Shield! +2 armor for 12s";}
            default -> "";
        };
        if(label.isEmpty())return;
        tick(p);
        p.displayClientMessage(Component.literal(k.label+": "+label),true);
        p.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(),SoundSource.PLAYERS,0.65F,1.3F);
    }
    static void tick(ServerPlayer p){
        if(!p.isAlive()||BeeOwnershipData.get(p.serverLevel()).recalled(p.getUUID())){recall(p);return;}
        var m=ACTIVE.get(p.getUUID());
        if(m!=null){m.entrySet().removeIf(e->e.getValue()<=now(p));if(m.isEmpty())ACTIVE.remove(p.getUUID());}
        var g=BeeSpecialAbilities.gifted(p);
        update(p,g);
    }
    private static void update(ServerPlayer p,EnumSet<CompanionBee.Kind> g){
        var mult=AttributeModifier.Operation.MULTIPLY_TOTAL;var add=AttributeModifier.Operation.ADDITION;
        mod(p,Attributes.MOVEMENT_SPEED,HASTY,"Hasty Bee",0.15,mult,active(p,CompanionBee.Kind.HASTY));
        mod(p,Attributes.MOVEMENT_SPEED,NINJA,"Ninja Bee",0.20,mult,active(p,CompanionBee.Kind.NINJA));
        mod(p,Attributes.MOVEMENT_SPEED,VECTOR,"Vector Bee",0.10,mult,active(p,CompanionBee.Kind.VECTOR));
        mod(p,Attributes.ARMOR,GUARD,"Guardian Bee",2,add,active(p,CompanionBee.Kind.GUARDIAN));
        mod(p,Attributes.MOVEMENT_SPEED,G_SPEED,"Gifted Hasty Bee",0.03,mult,g.contains(CompanionBee.Kind.HASTY));
        mod(p,Attributes.MOVEMENT_SPEED,G_NINJA,"Gifted Ninja Bee",0.03,mult,g.contains(CompanionBee.Kind.NINJA));
        mod(p,Attributes.ARMOR,G_ARMOR,"Gifted Stubborn Bee",1,add,g.contains(CompanionBee.Kind.STUBBORN));
        mod(p,Attributes.ARMOR_TOUGHNESS,G_TOUGH,"Gifted Guardian Bee",1,add,g.contains(CompanionBee.Kind.GUARDIAN));
        mod(p,Attributes.LUCK,G_LUCK,"Gifted Shy Bee",1,add,g.contains(CompanionBee.Kind.SHY));
    }
    static void recall(ServerPlayer p){ACTIVE.remove(p.getUUID());update(p,EnumSet.noneOf(CompanionBee.Kind.class));}
    static int fortune(ServerPlayer p){
        return (active(p,CompanionBee.Kind.PROSPECTOR)?1:0)+(BeeSpecialAbilities.gifted(p).contains(CompanionBee.Kind.PROSPECTOR)?1:0);
    }
    static int miningPercent(ServerPlayer p){
        var g=BeeSpecialAbilities.gifted(p);
        float bonus=0;
        if(active(p,CompanionBee.Kind.CARPENTER))bonus+=0.30F;
        if(active(p,CompanionBee.Kind.VECTOR))bonus+=0.30F;
        if(g.contains(CompanionBee.Kind.CARPENTER))bonus+=0.05F;
        if(g.contains(CompanionBee.Kind.VECTOR))bonus+=0.10F;
        if(g.contains(CompanionBee.Kind.FUZZY))bonus+=0.05F;
        return Math.round(bonus*100)+CoconutBeltEvents.miningPercent(p);
    }
    @SubscribeEvent public static void mining(PlayerEvent.BreakSpeed e){
        if(e.getEntity() instanceof ServerPlayer p) e.setNewSpeed(e.getNewSpeed()*(1+miningPercent(p)/100F));
    }
    @SubscribeEvent public static void damage(LivingDamageEvent e){
        if(e.getEntity() instanceof ServerPlayer p){
            var g=BeeSpecialAbilities.gifted(p);float mult=1;
            if(active(p,CompanionBee.Kind.STUBBORN))mult*=0.85F;
            if(e.getSource().is(DamageTypes.FALL)){
                if(active(p,CompanionBee.Kind.COURIER))mult*=0.5F;
                if(g.contains(CompanionBee.Kind.COURIER))mult*=0.9F;
            }
            if(e.getSource().is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION)&&g.contains(CompanionBee.Kind.BOMBER))mult*=0.95F;
            e.setAmount(e.getAmount()*mult);
        }
        if(e.getSource().getEntity() instanceof ServerPlayer p && e.getSource().getDirectEntity() instanceof net.minecraft.world.entity.projectile.Projectile
                && BeeSpecialAbilities.gifted(p).contains(CompanionBee.Kind.LOOKER))e.setAmount(e.getAmount()*1.05F);
    }
}
