package com.example.coconutbackpack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.TridentItem;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = CoconutBackpackMod.MODID)
public final class ScorchingStarEvents {
    private static final String KEY = "coconutbackpack_scorching_star";
    private static final int REQUIRED = 50;
    private static final int ACTIVE_TICKS = 400;
    private static final int COOLDOWN_TICKS = 6000;
    private static final double RADIUS = 15.0;
    private static final Map<UUID, Charge> CHARGES = new HashMap<>();
    private record Charge(int target, int tick) {}
    // Original four-bar, 120 BPM blaze percussion loop.
    private static void playStarBeat(ServerPlayer player, int elapsed) {
        int beat = elapsed % 40;
        int bar = (elapsed / 40) % 4;
        if (beat == 0 || beat == 20) {
            player.playNotifySound(SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.65F, bar == 3 ? 0.85F : 0.65F);
        }
        if (beat == 10 || beat == 30) {
            player.playNotifySound(SoundEvents.BLAZE_HURT, SoundSource.PLAYERS, 0.45F, 1.25F);
        }
        if (beat == 5 || beat == 15 || beat == 25 || beat == 35) {
            player.playNotifySound(SoundEvents.BLAZE_AMBIENT, SoundSource.PLAYERS, 0.25F, 1.55F);
        }
        if (beat == 17 || (bar == 3 && (beat == 32 || beat == 37))) {
            player.playNotifySound(SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.35F, 1.1F);
        }
    }

    private static boolean wears(Player p) {
        return p.getItemBySlot(EquipmentSlot.HEAD).is(CoconutBackpackMod.DEMON_MASK.get());
    }

    private static CompoundTag data(ServerPlayer p) {
        CompoundTag root = p.getPersistentData();
        if (!root.contains(KEY)) root.put(KEY, new CompoundTag());
        return root.getCompound(KEY);
    }

    private static long now(ServerPlayer p) {
        return p.getServer().overworld().getGameTime();
    }

    public static int active(ServerPlayer p) {
        return wears(p) ? (int)Math.max(0, data(p).getLong("activeUntil") - now(p)) : 0;
    }

    public static int cooldown(ServerPlayer p) {
        CompoundTag d = data(p);
        return (int)Math.max(0, d.getLong("readyAt") - Math.max(now(p), d.getLong("activeUntil")));
    }

    public static int hits(ServerPlayer p) { return data(p).getInt("hits"); }

    public static int burning(ServerPlayer p) {
        if (active(p) == 0) return 0;
        return p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(RADIUS),
                e -> e != p && e.isAlive() && !e.isSpectator() && e.isOnFire()
                        && e.distanceToSqr(p) <= RADIUS * RADIUS).size();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onAttack(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        CHARGES.remove(p.getUUID());
        if (!wears(p) || active(p) > 0 || cooldown(p) > 0) return;
        var item = p.getMainHandItem().getItem();
        if (event.getTarget() instanceof LivingEntity
                && (item instanceof SwordItem || item instanceof AxeItem || item instanceof TridentItem)
                && p.getAttackStrengthScale(0.5F) >= 1.0F) {
            CHARGES.put(p.getUUID(), new Charge(event.getTarget().getId(), p.tickCount));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent event) {
        if (event.getEntity().level().isClientSide || event.getAmount() <= 0.0F) return;
        if (event.getSource().getEntity() instanceof ServerPlayer p && wears(p)) {
            if (active(p) > 0) event.setAmount(event.getAmount() * (1.0F + Math.min(15, burning(p)) * 0.02F));
            Charge c = CHARGES.get(p.getUUID());
            if (c != null && c.target() == event.getEntity().getId() && c.tick() == p.tickCount
                    && event.getSource().getDirectEntity() == p && event.getSource().is(DamageTypes.PLAYER_ATTACK)) {
                CHARGES.remove(p.getUUID());
                if (active(p) == 0 && cooldown(p) == 0) {
                    CompoundTag d = data(p);
                    int n = d.getInt("hits") + 1;
                    if (n >= REQUIRED) {
                        d.putInt("hits", 0);
                        long end = now(p) + ACTIVE_TICKS;
                        d.putLong("activeUntil", end);
                        d.putLong("readyAt", end + COOLDOWN_TICKS);
                        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 45, 0, true, false, true));
                    } else d.putInt("hits", n);
                }
            }
        } else if (event.getSource().getEntity() instanceof CompanionBee bee && bee.kind().red() && BeeCompanionEvents.ownerOf(bee) instanceof ServerPlayer owner && active(owner) > 0) {
            event.setAmount(event.getAmount() * 1.15F);
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p) || !p.isAlive()) return;
        if (!wears(p)) {
            CHARGES.remove(p.getUUID());
            return;
        }
        int remaining = active(p);
        if (remaining <= 0) return;
        playStarBeat(p, ACTIVE_TICKS - remaining);
        if (p.tickCount % 10 == 0) {
            MobEffectInstance existing = p.getEffect(MobEffects.DAMAGE_RESISTANCE);
            if (existing == null || (existing.getAmplifier() == 0 && existing.getDuration() <= 20)) {
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, Math.min(20, active(p)), 0, true, false, true));
            }
        }
        if (p.tickCount % 3 != 0) return;
        ServerLevel level = p.serverLevel();
        double spin = p.tickCount * 0.055;
        double scale = 0.9 + Math.min(1.0, burning(p) * 0.05);
        double y = p.getEyeY() + 1.35;
        // Two perpendicular rotating five-point star outlines, visible from every side.
        for (int plane = 0; plane < 2; plane++) {
            double yaw = spin + plane * Math.PI / 2.0;
            for (int k = 0; k < 10; k++) {
                double a = Math.PI / 2 + k * Math.PI / 5;
                double b = a + Math.PI / 5;
                double r1 = scale * (k % 2 == 0 ? 1 : 0.42);
                double r2 = scale * (k % 2 == 0 ? 0.42 : 1);
                for (int j = 0; j < 5; j++) {
                    double t = j / 5.0;
                    double u = Math.cos(a)*r1*(1-t) + Math.cos(b)*r2*t;
                    double v = Math.sin(a)*r1*(1-t) + Math.sin(b)*r2*t;
                    level.sendParticles(ParticleTypes.FLAME, p.getX()+u*Math.cos(yaw), y+v,
                            p.getZ()+u*Math.sin(yaw), 1, 0, 0, 0, 0);
                }
            }
        }
        level.sendParticles(ParticleTypes.SMALL_FLAME, p.getX(), y, p.getZ(), 4, 0.17, 0.17, 0.17, 0.01);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        CHARGES.remove(event.getEntity().getUUID());
    }
}
