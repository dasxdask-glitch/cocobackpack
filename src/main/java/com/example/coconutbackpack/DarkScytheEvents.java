package com.example.coconutbackpack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = CoconutBackpackMod.MODID)
public final class DarkScytheEvents {
    public static final int FLAME_TICKS = 120;
    private static final int BURN_SECONDS = 5;
    private static final double SPEED = 0.2;
    private static final int TRAVEL_TICKS = 60; // same 12-block reach, twice as fast
    private static final Map<UUID, FlameBurst> FLAMES = new HashMap<>();

    private record FlameBurst(ResourceKey<Level> dimension, Vec3 origin, double yaw, long start) {}

    public static void spawnFlames(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 origin = player.position().add(0.0, player.getBbHeight() * 0.5, 0.0);
        double yaw = Math.toRadians(player.getYRot());
        FLAMES.put(player.getUUID(), new FlameBurst(level.dimension(), origin, yaw, level.getGameTime()));
        level.playSound(null, origin.x, origin.y, origin.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.0F, 0.85F);
        level.playSound(null, origin.x, origin.y, origin.z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.6F, 1.25F);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        FlameBurst burst = FLAMES.get(player.getUUID());
        if (burst == null) return;
        ServerLevel level = player.serverLevel();
        long age = level.getGameTime() - burst.start();
        if (!burst.dimension().equals(level.dimension()) || !player.isAlive() || age > TRAVEL_TICKS) {
            FLAMES.remove(player.getUUID());
            return;
        }
        // A connected crescent wave, not three separate streams.
        double distance = SPEED * age;
        double previousDistance = SPEED * Math.max(0, age - 1);
        for (int i = 0; i <= 24; i++) {
            double angle = burst.yaw() + Math.toRadians(-50 + i * (100.0 / 24));
            Vec3 direction = new Vec3(-Math.sin(angle), 0.0, Math.cos(angle));
            Vec3 pos = burst.origin().add(direction.scale(distance));
            Vec3 previous = burst.origin().add(direction.scale(previousDistance));
            level.sendParticles(ParticleTypes.FLAME, pos.x, pos.y, pos.z, 3, 0.08, 0.12, 0.08, 0.01);
            if (i % 3 == 0) level.sendParticles(ParticleTypes.SMOKE, pos.x, pos.y + 0.1, pos.z, 1, 0.04, 0.05, 0.04, 0.01);
            AABB contact = new AABB(previous, pos).inflate(0.55);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, contact,
                    e -> e.isAlive() && e != player && e instanceof Enemy)) {
                target.setSecondsOnFire(BURN_SECONDS);
            }
        }
        if (age % 20 == 0) {
            Vec3 pos = burst.origin().add(new Vec3(-Math.sin(burst.yaw()),0,Math.cos(burst.yaw())).scale(distance));
            level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.FIRE_AMBIENT, SoundSource.PLAYERS, 0.45F, 1.0F);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        FLAMES.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent event) {
        if (event.getEntity().level().isClientSide || event.getAmount() <= 0.0F) return;
        if (event.getSource().getEntity() instanceof Player player
                && event.getSource().getDirectEntity() == player
                && event.getSource().is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK)
                && player.getMainHandItem().is(CoconutBackpackMod.DARK_SCYTHE.get())
                && event.getEntity().isOnFire()) {
            event.setAmount(event.getAmount() * 3.0F);
        }
    }
}
