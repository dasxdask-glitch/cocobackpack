package com.example.coconutbackpack;

import java.util.UUID;
import java.util.EnumSet;
import net.minecraft.nbt.CompoundTag;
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
        BASIC("Basic Bee", "Basic", 10, 2),
        BRAVE("Brave Bee", "Rare", 12, 4),
        RAGE("Rage Bee", "Epic", 14, 4),
        FIRE("Fire Bee", "Epic", 14, 4),
        MUSIC("Music Bee", "Legendary", 18, 5),
        DIGITAL("Digital Bee", "Mythic", 24, 7);

        final String label, rarity;
        final double health;
        final float damage;
        Kind(String label, String rarity, double health, float damage) {
            this.label=label; this.rarity=rarity; this.health=health; this.damage=damage;
        }
    }

    private UUID ownerId;
    private Kind kind = Kind.BASIC;
    private int attackWait;
    private int abilityWait;

    public CompanionBee(EntityType<? extends Bee> type, Level level) {
        super(type, level);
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

    public Kind kind() { return kind; }

    private void setKind(Kind next) {
        kind = next;
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(next.health);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(next.damage);
        setHealth(getMaxHealth());
        setCustomName(Component.literal(next.label + " [" + next.rarity + "]"));
        setCustomNameVisible(true);
    }

    public void reroll() {
        int n = getRandom().nextInt(1000);
        if (n < 700) setKind(Kind.BRAVE);
        else if (n < 950) setKind(getRandom().nextBoolean() ? Kind.RAGE : Kind.FIRE);
        else if (n < 999) setKind(Kind.MUSIC);
        else setKind(Kind.DIGITAL);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (ownerId != null) tag.putUUID("CompanionOwner", ownerId);
        tag.putString("CompanionKind", kind.name());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("CompanionOwner")) ownerId = tag.getUUID("CompanionOwner");
        float oldHealth = getHealth();
        try { setKind(Kind.valueOf(tag.getString("CompanionKind"))); }
        catch (IllegalArgumentException ex) { setKind(Kind.BASIC); }
        setHealth(Math.min(oldHealth, getMaxHealth()));
        setPersistenceRequired();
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
            LivingEntity target = null;
            double best = 12 * 12;
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(12),
                    e -> e instanceof Enemy && e.isAlive() && !e.isSpectator() && !p.isAlliedTo(e))) {
                double d = e.distanceToSqr(CompanionBee.this);
                if (d < best) { best=d; target=e; }
            }
            if (kind == Kind.MUSIC && abilityWait <= 0) {
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 100, 0));
                abilityWait = 300;
            }
            if (target != null) {
                getLookControl().setLookAt(target, 30, 30);
                getNavigation().moveTo(target.getX(), target.getY()+target.getBbHeight()*0.5, target.getZ(), 1.25);
                if (distanceToSqr(target) <= 2.25 && attackWait <= 0 && hasLineOfSight(target)) {
                    float damage = kind.damage;
                    if (kind == Kind.RAGE && abilityWait <= 0) {
                        damage *= 1.75F;
                        abilityWait=100;
                    }
                    if (target.hurt(damageSources().mobAttack(CompanionBee.this), damage) && kind == Kind.FIRE) {
                        target.setSecondsOnFire(4);
                    }
                    attackWait = kind == Kind.DIGITAL ? 12 : 24;
                }
            } else {
                double phase = tickCount * 0.04 + (getId() % 9);
                double x=p.getX()+Math.cos(phase)*2, y=p.getY()+1.5, z=p.getZ()+Math.sin(phase)*2;
                if (distanceToSqr(x,y,z)>1.0) getNavigation().moveTo(x,y,z,1.0);
                else getNavigation().stop();
            }
        }
    }
}
