package com.example.coconutbackpack;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.DustParticleOptions;
import org.joml.Vector3f;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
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
public final class BeeSpecialAbilities {
    private static final UUID SPEED = UUID.fromString("32a451c0-3012-47a2-8b2e-c75ae0f8810f");
    private static final UUID HEALTH = UUID.fromString("32a451c0-3012-47a2-8b2e-c75ae0f88110");
    private static final UUID BLUE_ARMOR = UUID.fromString("32a451c0-3012-47a2-8b2e-c75ae0f88113");
    private static final UUID BLUE_HEALTH = UUID.fromString("32a451c0-3012-47a2-8b2e-c75ae0f88114");
    private static final UUID BLUE_SPEED = UUID.fromString("32a451c0-3012-47a2-8b2e-c75ae0f88115");
    private static final UUID BABY = UUID.fromString("32a451c0-3012-47a2-8b2e-c75ae0f88116");
    private static final UUID PUPPY = UUID.fromString("32a451c0-3012-47a2-8b2e-c75ae0f88117");
    private static final UUID FESTIVE = UUID.fromString("32a451c0-3012-47a2-8b2e-c75ae0f88118");
    private static final UUID MUSIC_ATTACK = UUID.fromString("32a451c0-3012-47a2-8b2e-c75ae0f88111");
    private static final UUID MUSIC_SPEED = UUID.fromString("32a451c0-3012-47a2-8b2e-c75ae0f88112");
    private static final Map<UUID, Long> MUSIC = new HashMap<>();
    private static final Map<UUID, EnumMap<CompanionBee.Kind, Token>> TOKENS = new HashMap<>();
    private static final Map<UUID, Targets> TARGETS = new HashMap<>();
    private static final Map<UUID, Long> FOCUS = new HashMap<>(), SPICY = new HashMap<>(), DIGITAL = new HashMap<>();
    private record Token(ResourceKey<Level> dimension, Vec3 point, UUID bee, long end) {}
    private record Targets(ResourceKey<Level> dimension, List<Vec3> points, int mask, long end, UUID bee) {}
    private static long now(ServerPlayer p) { return p.getServer().overworld().getGameTime(); }
    private static boolean active(Map<UUID,Long> map, ServerPlayer p) { return !BeeOwnershipData.get(p.serverLevel()).recalled(p.getUUID()) && map.getOrDefault(p.getUUID(),0L)>now(p); }
    static EnumSet<CompanionBee.Kind> gifted(ServerPlayer p) {
        EnumSet<CompanionBee.Kind> kinds=EnumSet.noneOf(CompanionBee.Kind.class);
        BeeOwnershipData data=BeeOwnershipData.get(p.serverLevel());
        if (data.recalled(p.getUUID())) return kinds;
        for (UUID id:data.ids(p.getUUID())) {
            Entity e=p.serverLevel().getEntity(id);
            if (e instanceof CompanionBee bee && bee.isAlive() && bee.gifted() && bee.ownedBy(p)) kinds.add(bee.kind());
        }
        return kinds;
    }

    public static String bonusLabel(CompanionBee.Kind kind) {
        return switch(kind) {
            case BASIC -> "+2 max health";
            case BRAVE -> "+5% player damage";
            case RAGE -> "+5% red bee damage";
            case FIRE -> "+5% player damage to burning enemies";
            case MUSIC -> "+2% movement speed";
            case DEMON -> "+7% red bee damage to burning enemies";
            case PRECISE -> "+5% projectile damage";
            case SPICY -> "+5% red bee damage";
            case DIGITAL -> "+7% player damage to slowed enemies";
            case BUCKO -> "+3% player melee damage";
            case BUBBLE -> "+3% blue bee damage to slowed enemies";
            case FROSTY -> "+3% player damage to slowed enemies";
            case DIAMOND -> "+1 armor";
            case TADPOLE -> "+1 max health";
            case BUOYANT -> "+3% movement speed";
            case BABY -> "+1 luck";
            case PUPPY -> "+1 max health";
            case FESTIVE -> "+2% movement speed";
            default -> ExtraBeeAbilities.bonusLabel(kind);
        };
    }

    private static Vec3 safePoint(ServerPlayer p, double dx, double dz) {
        ServerLevel level=p.serverLevel();
        BlockPos origin=BlockPos.containing(p.getX()+dx,p.getY(),p.getZ()+dz);
        for(int dy=2;dy>=-2;dy--) {
            BlockPos b=origin.offset(0,dy,0);
            if (level.getBlockState(b).getCollisionShape(level,b).isEmpty()
                    && level.getBlockState(b.above()).getCollisionShape(level,b.above()).isEmpty()
                    && !level.getBlockState(b.below()).getCollisionShape(level,b.below()).isEmpty())
                return Vec3.atBottomCenterOf(b).add(0,0.2,0);
        }
        return p.position().add(0,0.2,0);
    }

    public static boolean spawnToken(ServerPlayer p, CompanionBee bee) {
        if (BeeOwnershipData.get(p.serverLevel()).recalled(p.getUUID())) return false;
        var map=TOKENS.computeIfAbsent(p.getUUID(),k->new EnumMap<>(CompanionBee.Kind.class));
        if(map.containsKey(bee.kind())) return false;
        if(bee.kind()==CompanionBee.Kind.PRECISE && (TARGETS.containsKey(p.getUUID()) || active(FOCUS,p))) return false;
        if(bee.kind()==CompanionBee.Kind.SPICY && active(SPICY,p)) return false;
        if(bee.kind()==CompanionBee.Kind.DIGITAL && active(DIGITAL,p)) return false;
        double angle=p.getRandom().nextDouble()*Math.PI*2;
        Vec3 pos=safePoint(p,Math.cos(angle)*2.5,Math.sin(angle)*2.5);
        map.put(bee.kind(),new Token(p.serverLevel().dimension(),pos,bee.getUUID(),now(p)+200));
        p.playNotifySound(SoundEvents.NOTE_BLOCK_PLING.value(),SoundSource.PLAYERS,0.6F,1.3F);
        p.displayClientMessage(Component.literal(bee.kind().label + " ability token!"),true);
        return true;
    }

    private static void ring(ServerLevel level, Vec3 pos, SimpleParticleType type, double radius) {
        for(int i=0;i<8;i++){
            double a=i*Math.PI/4;
            level.sendParticles(type,pos.x+radius*Math.cos(a),pos.y+0.12,pos.z+radius*Math.sin(a),1,0,0,0,0);
        }
    }

    public static void preciseFlash(ServerLevel level, Vec3 start, Vec3 end, boolean purple, boolean large) {
        var dust = new DustParticleOptions(purple ? new Vector3f(0.75F,0.2F,1F)
                : new Vector3f(1F,0.18F,0.12F), large ? 1.5F : 0.85F);
        int steps = Math.max(2, Math.min(24, (int)(start.distanceTo(end)*2)));
        for(int i=0;i<=steps;i++){
            Vec3 v=start.lerp(end,(double)i/steps);
            level.sendParticles(dust,v.x,v.y,v.z,1,0,0,0,0);
        }
        level.sendParticles(ParticleTypes.CRIT,end.x,end.y,end.z,large?4:2,0.15,0.15,0.15,0.08);
        level.playSound(null,start.x,start.y,start.z,SoundEvents.NOTE_BLOCK_HAT.value(),SoundSource.NEUTRAL,0.65F,purple?1.7F:1.2F);
    }

    private static void targetCircle(ServerLevel level, Vec3 point, boolean activated, boolean purple) {
        var dust = new DustParticleOptions(activated ? new Vector3f(0.2F,1F,0.35F)
                : purple ? new Vector3f(0.75F,0.2F,1F) : new Vector3f(1F,0.12F,0.12F),1.8F);
        for (int i=0;i<12;i++) {
            double a=i*Math.PI/6;
            level.sendParticles(dust,point.x+Math.cos(a)*0.8,point.y+0.12,point.z+Math.sin(a)*0.8,1,0,0,0,0);
        }
        level.sendParticles(dust,point.x,point.y+0.12,point.z,1,0,0,0,0);
    }

    private static void pickup(ServerPlayer p, CompanionBee.Kind kind, UUID beeId) {
        long t=now(p);
        p.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(),SoundSource.PLAYERS,0.9F,1.5F);
        switch(kind) {
            case PRECISE -> {
                List<Vec3> points=new ArrayList<>();
                double angle=p.getRandom().nextDouble()*Math.PI*2;
                for(int i=0;i<3;i++) {
                    double a=angle+i*Math.PI*2/3;
                    points.add(safePoint(p,Math.cos(a)*4,Math.sin(a)*4));
                }
                TARGETS.put(p.getUUID(),new Targets(p.serverLevel().dimension(),points,0,t+240,beeId));
                p.displayClientMessage(Component.literal("Precise Bee: Target Practice! Step on all 3 circles!"),true);
            }
            case SPICY -> {
                SPICY.put(p.getUUID(),t+200);
                p.displayClientMessage(Component.literal("Spicy Bee: Spicy Surge! +25% red bee damage and flame aura for 10s"),true);
            }
            case DIGITAL -> {
                DIGITAL.put(p.getUUID(),t+160);
                p.displayClientMessage(Component.literal("Digital Bee: Glitch Field! +30% colorless bee damage for 8s"),true);
            }
            case BUCKO, BUBBLE, FROSTY, DIAMOND, TADPOLE, BUOYANT, BABY, PUPPY, FESTIVE, COOL, COBALT -> BlueGearEvents.beeBubble(p,kind);
            default -> ExtraBeeAbilities.activate(p,kind);
        }
    }

    private static void modifier(ServerPlayer p, net.minecraft.world.entity.ai.attributes.Attribute attr,
                                 UUID id, String label, double amount, AttributeModifier.Operation operation, boolean enabled) {
        var instance = p.getAttribute(attr);
        if (instance == null) return;
        if (enabled) {
            if (instance.getModifier(id) == null) instance.addTransientModifier(new AttributeModifier(id,label,amount,operation));
        } else if (instance.getModifier(id) != null) instance.removeModifier(id);
    }

    private static void updateMusic(ServerPlayer p) {
        boolean enabled = p.isAlive() && active(MUSIC,p);
        modifier(p, Attributes.ATTACK_DAMAGE, MUSIC_ATTACK, "Music Bee Strength", 3.0,
                AttributeModifier.Operation.ADDITION, enabled && !p.hasEffect(MobEffects.DAMAGE_BOOST));
        modifier(p, Attributes.MOVEMENT_SPEED, MUSIC_SPEED, "Music Bee Speed", 0.20,
                AttributeModifier.Operation.MULTIPLY_TOTAL, enabled && !p.hasEffect(MobEffects.MOVEMENT_SPEED));
        if (!enabled) MUSIC.remove(p.getUUID());
    }

    public static void musicBuff(ServerPlayer p) {
        if (BeeOwnershipData.get(p.serverLevel()).recalled(p.getUUID())) return;
        MUSIC.put(p.getUUID(), now(p)+100);
        updateMusic(p);
    }

    public static void refreshGifted(ServerPlayer p) {
        var kinds = p.isAlive() ? gifted(p) : EnumSet.noneOf(CompanionBee.Kind.class);
        modifier(p, Attributes.MOVEMENT_SPEED, SPEED, "Gifted Music Bee", 0.02,
                AttributeModifier.Operation.MULTIPLY_TOTAL, kinds.contains(CompanionBee.Kind.MUSIC));
        modifier(p, Attributes.MAX_HEALTH, HEALTH, "Gifted Basic Bee", 2,
                AttributeModifier.Operation.ADDITION, kinds.contains(CompanionBee.Kind.BASIC));
        modifier(p, Attributes.ARMOR, BLUE_ARMOR, "Gifted Diamond Bee", 1,
                AttributeModifier.Operation.ADDITION, kinds.contains(CompanionBee.Kind.DIAMOND));
        modifier(p, Attributes.MAX_HEALTH, BLUE_HEALTH, "Gifted Tadpole Bee", 1,
                AttributeModifier.Operation.ADDITION, kinds.contains(CompanionBee.Kind.TADPOLE));
        modifier(p, Attributes.MOVEMENT_SPEED, BLUE_SPEED, "Gifted Buoyant Bee", 0.03,
                AttributeModifier.Operation.MULTIPLY_TOTAL, kinds.contains(CompanionBee.Kind.BUOYANT));
        modifier(p, Attributes.LUCK, BABY, "Gifted Baby Bee", 1, AttributeModifier.Operation.ADDITION,kinds.contains(CompanionBee.Kind.BABY));
        modifier(p, Attributes.MAX_HEALTH, PUPPY, "Gifted Puppy Bee", 1, AttributeModifier.Operation.ADDITION,kinds.contains(CompanionBee.Kind.PUPPY));
        modifier(p, Attributes.MOVEMENT_SPEED, FESTIVE, "Gifted Festive Bee", 0.02, AttributeModifier.Operation.MULTIPLY_TOTAL,kinds.contains(CompanionBee.Kind.FESTIVE));
        if (p.getHealth()>p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }

    public static void recall(ServerPlayer p) {
        clear(p.getUUID());
        BlueGearEvents.recall(p);
        ExtraBeeAbilities.recall(p);
        MUSIC.remove(p.getUUID());
        updateMusic(p);
        refreshGifted(p);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if(event.phase!=TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        UUID id=p.getUUID();
        long t=now(p);
        ServerLevel level=p.serverLevel();
        if(!p.isAlive() || BeeOwnershipData.get(level).recalled(id)) {
            recall(p);
            return;
        }
        updateMusic(p);
        if(p.tickCount%20==0) refreshGifted(p);
        ExtraBeeAbilities.tick(p);
        var tokens=TOKENS.get(id);
        if(tokens!=null) {
            var iter=tokens.entrySet().iterator();
            while(iter.hasNext()) {
                var e=iter.next(); Token token=e.getValue();
                Entity source=level.getEntity(token.bee());
                if(t>=token.end() || !token.dimension().equals(level.dimension()) || !(source instanceof CompanionBee b) || !b.isAlive() || b.kind()!=e.getKey()) {iter.remove();continue;}
                if(p.position().distanceToSqr(token.point())<=1.0) {pickup(p,e.getKey(),token.bee());CoconutBeltEvents.token(p);DiamondDrain.token(p,e.getKey());ScorchingStarEvents.token(p,e.getKey());BlueGearEvents.token(p,e.getKey());iter.remove();continue;}
                if(t%8==0 && e.getKey().blue()) BlueGearEvents.bubbleVisual(level,token.point(),t,0.55);
                else if(t%5==0 && !e.getKey().blue()) {
                    SimpleParticleType type=switch(e.getKey()) {case PRECISE->ParticleTypes.CRIT;case SPICY->ParticleTypes.FLAME;case BUCKO,BUBBLE,FROSTY,DIAMOND,TADPOLE,BUOYANT->ParticleTypes.SPLASH;case BABY,PUPPY,FESTIVE->ParticleTypes.HAPPY_VILLAGER;default->ParticleTypes.ELECTRIC_SPARK;};
                    var color = switch(e.getKey()) {
                        case PRECISE -> new Vector3f(1,0.2F,0.2F);
                        case SPICY -> new Vector3f(1,0.5F,0.1F);
                        case BABY,PUPPY,FESTIVE,HASTY,LOOKER,STUBBORN,BOMBER,CARPENTER,NINJA,SHY,VECTOR,FUZZY,HONEY,SHOCKED,BUMBLE -> new Vector3f(0.9F,0.9F,0.25F);
                        default -> new Vector3f(0.2F,0.8F,1);
                    };
                    var glow = new DustParticleOptions(color,2.2F);
                    for(int i=0;i<8;i++){
                        double a=i*Math.PI/4;
                        level.sendParticles(glow,token.point().x+Math.cos(a)*0.6,token.point().y+0.65,token.point().z+Math.sin(a)*0.6,1,0,0,0,0);
                    }
                    level.sendParticles(glow,token.point().x,token.point().y+1.15,token.point().z,1,0,0,0,0);
                    level.sendParticles(type,token.point().x,token.point().y+0.5,token.point().z,1,0.1,0.15,0.1,0);
                }
            }
            if(tokens.isEmpty())TOKENS.remove(id);
        }
        Targets targets=TARGETS.get(id);
        if(targets!=null) {
            Entity source=level.getEntity(targets.bee());
            if(!targets.dimension().equals(level.dimension()) || !(source instanceof CompanionBee b)
                    || !b.isAlive() || b.kind()!=CompanionBee.Kind.PRECISE || !b.ownedBy(p)) {
                TARGETS.remove(id);
            } else {
                int mask=targets.mask();
                for(int i=0;i<3;i++) {
                    Vec3 point=targets.points().get(i);
                    if(t%5==0) targetCircle(level,point,(mask&(1<<i))!=0,i==2);
                    if((mask&(1<<i))==0 && p.position().distanceToSqr(point)<=1.0) {
                        mask|=1<<i;
                        p.playNotifySound(SoundEvents.NOTE_BLOCK_PLING.value(),SoundSource.PLAYERS,0.8F,1+Integer.bitCount(mask)*0.2F);
                        p.displayClientMessage(Component.literal("Precise Bee: Target Practice "+Integer.bitCount(mask)+"/3"),true);
                    }
                }
                if(mask==7 || t>=targets.end()) {
                    TARGETS.remove(id);
                    for(int i=0;i<3;i++) if((mask&(1<<i))!=0)
                        preciseFlash(level,b.getEyePosition(),targets.points().get(i),i==2,true);
                    if(mask==7) {
                        FOCUS.put(id,t+200);
                        p.displayClientMessage(Component.literal("Precise Bee: Precision! +50% damage for 10s"),true);
                    } else if(mask==4 && b.gifted()) {
                        FOCUS.put(id,t+100);
                        p.displayClientMessage(Component.literal("Gifted Precise Bee: Precise Mark! +50% damage for 5s"),true);
                    } else p.displayClientMessage(Component.literal("Precise Bee: Target Practice ended ("+Integer.bitCount(mask)+"/3)"),true);
                } else TARGETS.put(id,new Targets(targets.dimension(),targets.points(),mask,targets.end(),targets.bee()));
            }
        }
        if(active(SPICY,p)&&t%10==0) {
            if(t%20==0) ring(level,p.position(),ParticleTypes.FLAME,4);
            for(LivingEntity e:level.getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(4),e->e instanceof Enemy&&e.isAlive()&&e.distanceToSqr(p)<=16))e.setSecondsOnFire(4);
        }
        if(active(DIGITAL,p)&&t%10==0) {
            if(t%20==0) ring(level,p.position().add(0,0.5,0),ParticleTypes.ELECTRIC_SPARK,6);
            for(LivingEntity e:level.getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(6),e->e instanceof Enemy&&e.isAlive()&&e.distanceToSqr(p)<=36)){
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,30,1));
                e.addEffect(new MobEffectInstance(MobEffects.GLOWING,40,0));
            }
        }
    }

    @SubscribeEvent
    public static void damage(LivingDamageEvent event) {
        if(event.getEntity().level().isClientSide || event.getAmount()<=0)return;
        Entity attacker=event.getSource().getEntity();
        if(attacker instanceof ServerPlayer p){
            var kinds=gifted(p);
            float extra=active(FOCUS,p)?0.5F:0;
            if(kinds.contains(CompanionBee.Kind.BRAVE))extra+=0.05F;
            if(kinds.contains(CompanionBee.Kind.BUCKO)&&event.getSource().getDirectEntity()==p)extra+=0.03F;
            if(kinds.contains(CompanionBee.Kind.FROSTY)&&event.getEntity().hasEffect(MobEffects.MOVEMENT_SLOWDOWN))extra+=0.03F;
            if(kinds.contains(CompanionBee.Kind.FIRE)&&event.getEntity().isOnFire())extra+=0.05F;
            if(kinds.contains(CompanionBee.Kind.PRECISE)&&event.getSource().getDirectEntity() instanceof net.minecraft.world.entity.projectile.Projectile)extra+=0.05F;
            if(kinds.contains(CompanionBee.Kind.DIGITAL)&&event.getEntity().hasEffect(MobEffects.MOVEMENT_SLOWDOWN))extra+=0.07F;
            event.setAmount(event.getAmount()*(1+extra));
        } else if(attacker instanceof CompanionBee bee && BeeCompanionEvents.ownerOf(bee) instanceof ServerPlayer p){
            var kinds=gifted(p);
            float extra=0;
            if(bee.kind().red()){
                if(active(SPICY,p))extra+=0.25F;
                if(kinds.contains(CompanionBee.Kind.RAGE))extra+=0.05F;
                if(kinds.contains(CompanionBee.Kind.SPICY))extra+=0.05F;
                if(kinds.contains(CompanionBee.Kind.DEMON)&&event.getEntity().isOnFire())extra+=0.07F;
            }else if(bee.kind().blue()){
                if(kinds.contains(CompanionBee.Kind.BUBBLE)&&event.getEntity().hasEffect(MobEffects.MOVEMENT_SLOWDOWN))extra+=0.03F;
            }else if(active(DIGITAL,p))extra+=0.30F;
            event.setAmount(event.getAmount()*(1+extra));
        }
    }
    private static void clear(UUID id) {TOKENS.remove(id);TARGETS.remove(id);FOCUS.remove(id);SPICY.remove(id);DIGITAL.remove(id);}
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){
        clear(e.getEntity().getUUID());
        MUSIC.remove(e.getEntity().getUUID());
        if(e.getEntity() instanceof ServerPlayer p) { updateMusic(p); ExtraBeeAbilities.recall(p); }
    }
}
