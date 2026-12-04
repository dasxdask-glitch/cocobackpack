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
            case HONEY -> "+1 Fortune on eligible vanilla ores";
            case SHOCKED -> "10% fall damage reduction";
            case BUMBLE -> "+1 armor toughness";
            case COOL, COBALT -> "+3% mining speed";
            case RAD, RASCAL, RILEY, CRIMSON -> "+3% red bee damage";
            case LION -> "+3% colorless bee damage";
            case VICIOUS -> "+3% blue bee damage";
            case COMMANDER, DEMO, PHOTON -> "+5% mining speed";
            case EXHAUSTED, BEAR, GUMMY, TABBY, WINDY -> "+3% movement speed";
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
            case HONEY -> {start(p,k,300);yield "Fortune Gem! +1 Fortune on ores for 15s";}
            case SHOCKED -> {start(p,k,300);yield "Feather Step! Half fall damage for 15s";}
            case BUMBLE -> {start(p,k,240);yield "Guard! +2 armor for 12s";}
            case RAD, RASCAL, RILEY, CRIMSON, LION, VICIOUS -> {start(p,k,200);yield "Bee Power! +10% "+k.color().name().toLowerCase(java.util.Locale.ROOT)+" bee damage for 10s";}
            case COMMANDER, DEMO, PHOTON -> {start(p,k,300);yield "Focus! +20% mining speed for 15s";}
            case EXHAUSTED -> {p.getFoodData().eat(2,0.2F);yield "Energy! +2 food";}
            case BEAR, GUMMY, TABBY, WINDY -> {start(p,k,200);yield "Swift Step! +15% movement speed for 10s";}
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
    private static boolean groupActive(ServerPlayer p,CompanionBee.Kind... kinds){for(var k:kinds)if(active(p,k))return true;return false;}
    private static int groupGifted(EnumSet<CompanionBee.Kind> g,CompanionBee.Kind... kinds){int n=0;for(var k:kinds)if(g.contains(k))n++;return n;}
    private static final UUID NEW_SPEED=UUID.fromString("72a451c0-3012-47a2-8b2e-c75ae0f88110");
    private static final UUID NEW_GIFT_SPEED=UUID.fromString("72a451c0-3012-47a2-8b2e-c75ae0f88111");
    private static void update(ServerPlayer p,EnumSet<CompanionBee.Kind> g){
        var mult=AttributeModifier.Operation.MULTIPLY_TOTAL;var add=AttributeModifier.Operation.ADDITION;
        mod(p,Attributes.MOVEMENT_SPEED,HASTY,"Hasty Bee",0.15,mult,active(p,CompanionBee.Kind.HASTY));
        mod(p,Attributes.MOVEMENT_SPEED,NINJA,"Ninja Bee",0.20,mult,active(p,CompanionBee.Kind.NINJA));
        mod(p,Attributes.MOVEMENT_SPEED,VECTOR,"Vector Bee",0.10,mult,active(p,CompanionBee.Kind.VECTOR));
        mod(p,Attributes.ARMOR,GUARD,"Bumble Bee",2,add,active(p,CompanionBee.Kind.BUMBLE));
        mod(p,Attributes.MOVEMENT_SPEED,G_SPEED,"Gifted Hasty Bee",0.03,mult,g.contains(CompanionBee.Kind.HASTY));
        mod(p,Attributes.MOVEMENT_SPEED,G_NINJA,"Gifted Ninja Bee",0.03,mult,g.contains(CompanionBee.Kind.NINJA));
        mod(p,Attributes.ARMOR,G_ARMOR,"Gifted Stubborn Bee",1,add,g.contains(CompanionBee.Kind.STUBBORN));
        mod(p,Attributes.ARMOR_TOUGHNESS,G_TOUGH,"Gifted Bumble Bee",1,add,g.contains(CompanionBee.Kind.BUMBLE));
        mod(p,Attributes.LUCK,G_LUCK,"Gifted Shy Bee",1,add,g.contains(CompanionBee.Kind.SHY));
        mod(p,Attributes.MOVEMENT_SPEED,NEW_SPEED,"Bee Swift Step",.15,mult,groupActive(p,CompanionBee.Kind.BEAR,CompanionBee.Kind.GUMMY,CompanionBee.Kind.TABBY,CompanionBee.Kind.WINDY));
        var speed=p.getAttribute(Attributes.MOVEMENT_SPEED);
        if(speed!=null&&speed.getModifier(NEW_GIFT_SPEED)!=null)speed.removeModifier(NEW_GIFT_SPEED);
        int n=groupGifted(g,CompanionBee.Kind.EXHAUSTED,CompanionBee.Kind.BEAR,CompanionBee.Kind.GUMMY,CompanionBee.Kind.TABBY,CompanionBee.Kind.WINDY);
        mod(p,Attributes.MOVEMENT_SPEED,NEW_GIFT_SPEED,"Gifted bee speed",.03*n,mult,n>0);
    }
    static void recall(ServerPlayer p){ACTIVE.remove(p.getUUID());update(p,EnumSet.noneOf(CompanionBee.Kind.class));}
    static int fortune(ServerPlayer p){
        return (active(p,CompanionBee.Kind.HONEY)?1:0)+(BeeSpecialAbilities.gifted(p).contains(CompanionBee.Kind.HONEY)?1:0)+CoconutBeltEvents.fortune(p);
    }
    static int miningPercent(ServerPlayer p){
        var g=BeeSpecialAbilities.gifted(p);
        float bonus=0;
        if(active(p,CompanionBee.Kind.CARPENTER))bonus+=0.30F;
        if(active(p,CompanionBee.Kind.VECTOR))bonus+=0.30F;
        if(g.contains(CompanionBee.Kind.CARPENTER))bonus+=0.05F;
        if(g.contains(CompanionBee.Kind.VECTOR))bonus+=0.10F;
        if(g.contains(CompanionBee.Kind.FUZZY))bonus+=0.05F;
        if(groupActive(p,CompanionBee.Kind.COMMANDER,CompanionBee.Kind.DEMO,CompanionBee.Kind.PHOTON))bonus+=.20F;
        bonus+=.05F*groupGifted(g,CompanionBee.Kind.COMMANDER,CompanionBee.Kind.DEMO,CompanionBee.Kind.PHOTON);
        bonus+=.03F*groupGifted(g,CompanionBee.Kind.COOL,CompanionBee.Kind.COBALT);
        return Math.round(bonus*100)+CoconutBeltEvents.miningPercent(p)+BlueGearEvents.miningPercent(p);
    }
    @SubscribeEvent public static void mining(PlayerEvent.BreakSpeed e){
        if(e.getEntity() instanceof ServerPlayer p) e.setNewSpeed(e.getNewSpeed()*(1+miningPercent(p)/100F));
    }
    @SubscribeEvent public static void damage(LivingDamageEvent e){
        if(e.getSource().getEntity() instanceof CompanionBee bee && BeeCompanionEvents.ownerOf(bee) instanceof ServerPlayer owner){
            var pool=switch(bee.kind().color()){
                case RED -> new CompanionBee.Kind[]{CompanionBee.Kind.RAD,CompanionBee.Kind.RASCAL,CompanionBee.Kind.RILEY,CompanionBee.Kind.CRIMSON};
                case BLUE -> new CompanionBee.Kind[]{CompanionBee.Kind.VICIOUS};
                case COLORLESS -> new CompanionBee.Kind[]{CompanionBee.Kind.LION};
            };
            float bonus=groupActive(owner,pool)?.10F:0;
            bonus+=.03F*groupGifted(BeeSpecialAbilities.gifted(owner),pool);
            if(bonus>0)e.setAmount(e.getAmount()*(1+bonus));
        }
        if(e.getEntity() instanceof ServerPlayer p){
            var g=BeeSpecialAbilities.gifted(p);float mult=1;
            if(active(p,CompanionBee.Kind.STUBBORN))mult*=0.85F;
            if(e.getSource().is(DamageTypes.FALL)){
                if(active(p,CompanionBee.Kind.SHOCKED))mult*=0.5F;
                if(g.contains(CompanionBee.Kind.SHOCKED))mult*=0.9F;
            }
            if(e.getSource().is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION)&&g.contains(CompanionBee.Kind.BOMBER))mult*=0.95F;
            e.setAmount(e.getAmount()*mult);
        }
        if(e.getSource().getEntity() instanceof ServerPlayer p && e.getSource().getDirectEntity() instanceof net.minecraft.world.entity.projectile.Projectile
                && BeeSpecialAbilities.gifted(p).contains(CompanionBee.Kind.LOOKER))e.setAmount(e.getAmount()*1.05F);
    }
}
