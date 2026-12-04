package com.example.coconutbackpack;

import java.util.UUID;
import java.util.EnumSet;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class CompanionBee extends Bee {
    public enum Kind {
        BASIC("Basic Bee", "Common", 10, 2),
        BRAVE("Brave Bee", "Rare", 12, 4),
        RAGE("Rage Bee", "Epic", 14, 4),
        FIRE("Fire Bee", "Epic", 14, 4),
        MUSIC("Music Bee", "Legendary", 18, 5),
        DIGITAL("Digital Bee", "Event", 24, 7),
        DEMON("Demon Bee", "Legendary", 20, 6),
        PRECISE("Precise Bee", "Mythic", 24, 7),
        SPICY("Spicy Bee", "Mythic", 26, 7),
        BUCKO("Bucko Bee", "Epic", 12, 4),
        BUBBLE("Bubble Bee", "Epic", 14, 4),
        FROSTY("Frosty Bee", "Epic", 14, 4),
        DIAMOND("Diamond Bee", "Legendary", 20, 6),
        TADPOLE("Tadpole Bee", "Mythic", 24, 6),
        BUOYANT("Buoyant Bee", "Mythic", 26, 7),
        BABY("Baby Bee", "Legendary", 14, 1),
        PUPPY("Puppy Bee", "Event", 18, 3),
        FESTIVE("Festive Bee", "Event", 12, 3),
        HASTY("Hasty Bee", "Rare", 12, 3),
        LOOKER("Looker Bee", "Rare", 12, 3),
        STUBBORN("Stubborn Bee", "Rare", 16, 3),
        BOMBER("Bomber Bee", "Rare", 14, 4),
        CARPENTER("Carpenter Bee", "Legendary", 18, 4),
        NINJA("Ninja Bee", "Legendary", 18, 5),
        SHY("Shy Bee", "Legendary", 18, 4),
        VECTOR("Vector Bee", "Mythic", 24, 6),
        FUZZY("Fuzzy Bee", "Mythic", 26, 5),
        HONEY("Honey Bee", "Epic", 18, 3),
        SHOCKED("Shocked Bee", "Epic", 14, 3),
        BUMBLE("Bumble Bee", "Rare", 20, 3),
        COOL("Cool Bee", "Rare", 12, 3),
        RAD("Rad Bee", "Rare", 12, 3),
        RASCAL("Rascal Bee", "Rare", 12, 4),
        COMMANDER("Commander Bee", "Epic", 16, 4),
        DEMO("Demo Bee", "Epic", 14, 4),
        EXHAUSTED("Exhausted Bee", "Epic", 14, 3),
        RILEY("Riley Bee", "Epic", 14, 4),
        LION("Lion Bee", "Legendary", 22, 6),
        BEAR("Bear Bee", "Event", 22, 4),
        COBALT("Cobalt Bee", "Event", 20, 5),
        CRIMSON("Crimson Bee", "Event", 20, 5),
        GUMMY("Gummy Bee", "Event", 20, 4),
        PHOTON("Photon Bee", "Event", 20, 4),
        TABBY("Tabby Bee", "Event", 22, 5),
        VICIOUS("Vicious Bee", "Event", 24, 6),
        WINDY("Windy Bee", "Event", 20, 4);

        public enum Color { RED, BLUE, COLORLESS }
        public Color color() {
            return switch(this) {
                case RAD,RASCAL,RAGE,FIRE,RILEY,DEMON,SHY,PRECISE,SPICY,CRIMSON,FESTIVE -> Color.RED;
                case BUMBLE,COOL,BUBBLE,BUCKO,FROSTY,DIAMOND,NINJA,BUOYANT,TADPOLE,COBALT,VICIOUS -> Color.BLUE;
                default -> Color.COLORLESS;
            };
        }
        public boolean red() { return color()==Color.RED; }
        public boolean blue() { return color()==Color.BLUE; }
        public boolean hasBubbleAbility() { return this==BUCKO || this==BUBBLE || this==FROSTY || this==DIAMOND || this==TADPOLE || this==BUOYANT || this==COOL || this==COBALT; }
        public boolean utility() { return this==BABY || this==PUPPY || this==FESTIVE || ordinal()>=HASTY.ordinal(); }

        final String label, rarity;
        final double health;
        final float damage;
        Kind(String label, String rarity, double health, float damage) {
            this.label=label; this.rarity=rarity; this.health=health; this.damage=damage;
        }
    }

    private static final EntityDataAccessor<Integer> KIND_ID = SynchedEntityData.defineId(CompanionBee.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> GIFTED = SynchedEntityData.defineId(CompanionBee.class, EntityDataSerializers.BOOLEAN);
    private UUID ownerId;
    private Kind kind = Kind.BASIC;
    private int attackWait;
    private int abilityWait;
    private int lastGlitchNotice = -60;

    public CompanionBee(EntityType<? extends Bee> type, Level level) {
        super(type, level);
    }

    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(KIND_ID, 0);
        entityData.define(GIFTED, false);
    }

    @Override public boolean isPushable() { return false; }
    @Override public void push(Entity other) { }
    @Override public boolean canBeCollidedWith(){return false;}
    @Override public boolean canCollideWith(Entity other){return false;}
    @Override protected void pushEntities(){ }
    private static final UUID POP_FLIGHT=UUID.fromString("62a451c0-3012-47a2-8b2e-c75ae0f88112");
    private static final UUID BELT_FLIGHT=UUID.fromString("82a451c0-3012-47a2-8b2e-c75ae0f88104");
    private void updateFlight(){
        var attr=getAttribute(Attributes.FLYING_SPEED);
        if(attr==null)return;
        ServerPlayer p=owner();
        if(p!=null&&p.level()==level()){
            // FlyingMoveControl and player ground movement use different scales.
            // Preserve a walking-paced baseline, scaled to the owner's base speed.
            double base=Math.max(.02,Math.min(.4,p.getAttributeBaseValue(Attributes.MOVEMENT_SPEED)));
            attr.setBaseValue(base*6.0);
        }
        boolean boosted=p!=null&&p.level()==level()&&kind.blue()&&BlueGearEvents.blueSpeed(p);
        if(boosted){if(attr.getModifier(POP_FLIGHT)==null)attr.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(POP_FLIGHT,"Pop Star blue bee flight",.50,net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.MULTIPLY_TOTAL));}
        else if(attr.getModifier(POP_FLIGHT)!=null)attr.removeModifier(POP_FLIGHT);
        double bonus=p!=null&&p.level()==level()&&kind.color()==Kind.Color.COLORLESS?CoconutBeltEvents.flightBonus(p):0;
        var existing=attr.getModifier(BELT_FLIGHT);
        if(existing!=null&&(bonus==0||Math.abs(existing.getAmount()-bonus)>1e-6)){attr.removeModifier(BELT_FLIGHT);existing=null;}
        if(existing==null&&bonus>0)attr.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(BELT_FLIGHT,"Coconut Combo flight",bonus,net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.MULTIPLY_TOTAL));
    }

    @Override
    protected void registerGoals() {
        // Vanilla Bee retains references to its pollination and hive goals, even when inactive.
        super.registerGoals();
        goalSelector.getAvailableGoals().stream().map(g -> g.getGoal()).toList()
                .forEach(goalSelector::removeGoal);
        targetSelector.getAvailableGoals().stream().map(g -> g.getGoal()).toList()
                .forEach(targetSelector::removeGoal);
        goalSelector.addGoal(0, new CompanionGoal());
    }

    public void bind(ServerPlayer owner) {
        ownerId = owner.getUUID();
        setPersistenceRequired();
        setKind(Kind.BASIC);
    }

    public UUID ownerId() { return ownerId; }

    public boolean ownedBy(ServerPlayer p) { return p.getUUID().equals(ownerId); }

    public ServerPlayer owner() {
        return ownerId != null && level() instanceof ServerLevel s
                ? s.getServer().getPlayerList().getPlayer(ownerId) : null;
    }

    public Kind kind() { return Kind.values()[Math.max(0, Math.min(Kind.values().length - 1, entityData.get(KIND_ID)))]; }

    private void setKind(Kind next) {
        kind = next;
        entityData.set(KIND_ID, next.ordinal());
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(next.health*2.0);
        var armor=getAttribute(Attributes.ARMOR);if(armor!=null)armor.setBaseValue(6.0);
        var toughness=getAttribute(Attributes.ARMOR_TOUGHNESS);if(toughness!=null)toughness.setBaseValue(2.0);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(next.damage);
        setHealth(getMaxHealth());
        updateName();
        setCustomNameVisible(true);
    }

    public boolean gifted() { return entityData.get(GIFTED); }
    public void gift() { entityData.set(GIFTED, true); updateName(); }
    private void updateName() {
        setCustomName(Component.literal((gifted() ? "Gifted " : "") + kind.label + " [" + kind.rarity + " | " + kind.color().name() + "]")
                .withStyle(gifted() ? net.minecraft.ChatFormatting.GOLD : net.minecraft.ChatFormatting.WHITE));
    }

    public void resetToBasic() {
        entityData.set(GIFTED, false);
        abilityWait = 0;
        attackWait = 0;
        setKind(Kind.BASIC);
    }

    public boolean reroll(int mythicBasisPoints) {
        entityData.set(GIFTED,false);
        abilityWait=0;
        boolean mythic=getRandom().nextInt(10000)<mythicBasisPoints;
        String rarity=mythic?"Mythic":getRandom().nextInt(9990)<7000?"Rare":"";
        if(rarity.isEmpty())rarity=getRandom().nextInt(2990)<2500?"Epic":"Legendary";
        final String selected=rarity;
        Kind[] pool=java.util.Arrays.stream(Kind.values()).filter(k->k.rarity.equals(selected)).toArray(Kind[]::new);
        setKind(pool[getRandom().nextInt(pool.length)]);
        return mythic;
    }

    public void eventBee(Kind next) {
        if(!next.rarity.equals("Event"))return;
        entityData.set(GIFTED,false);
        abilityWait=0;attackWait=0;
        setKind(next);
    }

    private boolean holdStill() {
        ServerPlayer p = owner();
        return p != null && p.level() == level() && p.isAlive() && p.isShiftKeyDown()
                && distanceToSqr(p) <= 144
                && (p.getMainHandItem().is(CoconutBackpackMod.ROYAL_JELLY.get())
                || p.getOffhandItem().is(CoconutBackpackMod.ROYAL_JELLY.get())
                || p.getMainHandItem().is(net.minecraft.world.item.Items.HONEYCOMB)
                || p.getOffhandItem().is(net.minecraft.world.item.Items.HONEYCOMB)
                || p.getMainHandItem().is(net.minecraft.world.item.Items.DIAMOND)
                || p.getOffhandItem().is(net.minecraft.world.item.Items.DIAMOND)
                || p.getMainHandItem().is(net.minecraft.world.item.Items.NETHER_STAR)
                || p.getOffhandItem().is(net.minecraft.world.item.Items.NETHER_STAR));
    }

    @Override public void tick() {
        if(!level().isClientSide){updateFlight();if(!isSilent())setSilent(true);}
        if (!level().isClientSide && holdStill()) {
            getNavigation().stop();
            getMoveControl().setWantedPosition(getX(), getY(), getZ(), 0);
            setDeltaMovement(Vec3.ZERO);
        }
        super.tick();
        if (!level().isClientSide && holdStill()) setDeltaMovement(Vec3.ZERO);
    }

    @Override public void travel(Vec3 movement) {
        if (!level().isClientSide && holdStill()) {
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        super.travel(movement);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (ownerId != null) tag.putUUID("CompanionOwner", ownerId);
        tag.putString("CompanionKind", kind.name());
        tag.putBoolean("CompanionGifted", gifted());
        tag.putInt("CompanionAttackWait", attackWait);
        tag.putInt("CompanionAbilityWait", abilityWait);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("CompanionOwner")) ownerId = tag.getUUID("CompanionOwner");
        float oldHealth = getHealth();
        float oldMax = Math.max(1,getMaxHealth());
        try { setKind(Kind.valueOf(tag.getString("CompanionKind"))); }
        catch (IllegalArgumentException ex) { setKind(Kind.BASIC); }
        entityData.set(GIFTED, tag.getBoolean("CompanionGifted"));
        updateName();
        setHealth(Math.min(oldHealth/oldMax*getMaxHealth(), getMaxHealth()));
        attackWait = tag.getInt("CompanionAttackWait");
        abilityWait = tag.getInt("CompanionAbilityWait");
        setPersistenceRequired();
    }

    private void announce(ServerPlayer p, String ability) {
        p.displayClientMessage(Component.literal(kind.label + ": " + ability).withStyle(net.minecraft.ChatFormatting.GOLD), true);
    }

    private void particles(net.minecraft.core.particles.SimpleParticleType type) {
        if (level() instanceof ServerLevel s) s.sendParticles(type, getX(), getY()+0.3, getZ(), 2, 0.35,0.3,0.35,0.02);
    }

    private class CompanionGoal extends Goal {
        CompanionGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() { return owner() != null && owner().level() == level() && owner().isAlive(); }
        @Override public boolean canContinueToUse() { return canUse(); }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void stop() { getNavigation().stop(); }
        @Override public void tick() {
            ServerPlayer p = owner();
            if (p == null) return;
            if (holdStill()) {
                getNavigation().stop();
                setDeltaMovement(Vec3.ZERO);
                return;
            }
            if (attackWait > 0) attackWait--;
            if (abilityWait > 0) abilityWait--;
            if (distanceToSqr(p) > 24 * 24) {
                for (int i = 0; i < 10; i++) {
                    Vec3 v = p.position().add(getRandom().nextDouble()*4-2, 1.5, getRandom().nextDouble()*4-2);
                    if (level().noCollision(CompanionBee.this, getBoundingBox().move(v.subtract(position())))) {
                        teleportTo(v.x, v.y, v.z);
                        getNavigation().stop();
                        return;
                    }
                }
            }
            LivingEntity target = BeeCompanionEvents.assistTarget(p);
            double best = 12 * 12;
            if(target==null){
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(12),
                    e -> e instanceof Enemy && e.isAlive() && !e.isSpectator() && !p.isAlliedTo(e))) {
                double d = e.distanceToSqr(CompanionBee.this);
                if (d < best) { best=d; target=e; }
            }
            }
            if (gifted() && tickCount % 40 == 0) particles(ParticleTypes.END_ROD);
            if (abilityWait <= 0 && (kind.utility() || kind.hasBubbleAbility() || (target != null && (kind == Kind.PRECISE || kind == Kind.SPICY || kind == Kind.DIGITAL)))
                    && BeeSpecialAbilities.spawnToken(p, CompanionBee.this)) {
                abilityWait = kind == Kind.SPICY || kind == Kind.BUOYANT ? 1000 : kind.hasBubbleAbility() ? 600 : kind.utility() ? 1200 : 800;
            }
            if (abilityWait <= 0 && kind == Kind.BASIC && p.getHealth() < p.getMaxHealth()) {
                p.heal(1.0F);
                abilityWait = 800;
                particles(ParticleTypes.HEART);
                announce(p, "Healing Buzz (+0.5 heart)");
            }
            if (kind == Kind.MUSIC && abilityWait <= 0) {
                BeeSpecialAbilities.musicBuff(p);
                abilityWait = 600;
                particles(ParticleTypes.NOTE);
                announce(p, "Melody (Strength + Speed, 5s)");
                p.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.6F, 1.4F);
            }
            if (target != null) {
                getLookControl().setLookAt(target, 30, 30);
                // Precise Bee uses a magical particle burst rather than a contact attack.
                if (kind == Kind.PRECISE) {
                    if (distanceToSqr(target) > 100 || !hasLineOfSight(target)) {
                        getNavigation().moveTo(target.getX(), target.getY()+1.5, target.getZ(), 1.0);
                    } else {
                        getNavigation().stop();
                        if (attackWait <= 0 && level() instanceof ServerLevel s) {
                            boolean critical = getRandom().nextFloat() < 0.05F;
                            boolean superCrit = critical && getRandom().nextFloat() < 0.2F;
                            float damage = kind.damage * (superCrit ? 2.0F : critical ? 1.5F : 1.0F);
                            BeeSpecialAbilities.preciseFlash(s, getEyePosition(), target.getEyePosition(), superCrit, critical);
                            if (target.hurt(damageSources().mobAttack(CompanionBee.this), damage)) {
                                if (superCrit) announce(p, "Super-Crit!");
                                else if (critical) announce(p, "Critical burst!");
                            }
                            attackWait = 40;
                        }
                    }
                    return;
                }
                getNavigation().moveTo(target.getX(), target.getY()+target.getBbHeight()*0.5, target.getZ(), 1.25);
                if (distanceToSqr(target) <= 2.25 && attackWait <= 0 && hasLineOfSight(target)) {
                    float damage = kind.damage;
                    if (kind == Kind.RAGE && abilityWait <= 0) {
                        damage *= 1.75F;
                        abilityWait=200;
                        particles(ParticleTypes.ANGRY_VILLAGER);
                        announce(p, "Rage Strike");
                        BeeSpecialAbilities.spawnToken(p,CompanionBee.this);
                    }
                    if (kind == Kind.BRAVE && abilityWait <= 0) {
                        damage *= 1.5F;
                        abilityWait = 200;
                        particles(ParticleTypes.CRIT);
                        announce(p, "Brave Strike");
                    }
                    if (target.hurt(damageSources().mobAttack(CompanionBee.this), damage)) {
                        if (kind == Kind.FIRE || kind == Kind.DEMON) {
                            target.setSecondsOnFire(kind == Kind.DEMON ? 6 : 4);
                            if (abilityWait <= 0) {
                                for (LivingEntity near : level().getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(3),
                                        e -> e instanceof Enemy && e.isAlive())) near.setSecondsOnFire(4);
                                abilityWait = 320;
                                particles(ParticleTypes.FLAME);
                                announce(p, kind == Kind.DEMON ? "Infernal Burst" : "Flame Burst");
                                BeeSpecialAbilities.spawnToken(p,CompanionBee.this);
                            }
                        }
                        if (kind == Kind.DEMON) target.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 0));
                        if (kind == Kind.DIGITAL && tickCount - lastGlitchNotice >= 200) {
                            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1));
                            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0));
                            particles(ParticleTypes.ELECTRIC_SPARK);
                            if (tickCount - lastGlitchNotice >= 200) { announce(p, "Glitch Strike"); lastGlitchNotice = tickCount; }
                        }
                    }
                    attackWait = kind == Kind.DIGITAL ? 12 : 24;
                }
            } else {
                double phase = tickCount * 0.04 + (getId() % 9);
                double x=p.getX()+Math.cos(phase)*2, y=p.getY()+1.5, z=p.getZ()+Math.sin(phase)*2;
                if (distanceToSqr(x,y,z)>1.0) {
                    double catchup=Math.max(1.0,Math.min(2.5,distanceTo(p)/4.0));
                    getNavigation().moveTo(x,y,z,catchup);
                }
                else getNavigation().stop();
            }
        }
    }
}
