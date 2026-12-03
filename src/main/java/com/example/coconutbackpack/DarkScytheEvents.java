package com.example.coconutbackpack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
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
    private static final int SOUL_FIRE_RADIUS = 12;
    private static final String SOUL_MARK = "coconutbackpack_soul_flame_until";
    private static final double SPEED = 0.2;
    private static final int TRAVEL_TICKS = 60; // same 12-block reach, twice as fast
    private static final Map<UUID, FlameBurst> FLAMES = new HashMap<>();

    private record FlameBurst(ResourceKey<Level> dimension, Vec3 origin, Vec3[] directions, long start) {}

    public static void spawnFlames(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 origin = player.position().add(0.0, player.getBbHeight() * 0.5, 0.0);
        Vec3[] directions = new Vec3[3];
        for (int i = 0; i < directions.length; i++) {
            double yaw = Math.toRadians(player.getYRot() + (i - 1) * 35.0);
            directions[i] = new Vec3(-Math.sin(yaw), 0.0, Math.cos(yaw));
        }
        convertNearbyFire(level, player.blockPosition());
        FLAMES.put(player.getUUID(), new FlameBurst(level.dimension(), origin, directions, level.getGameTime()));
        level.playSound(null, origin.x, origin.y, origin.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.0F, 0.85F);
        level.playSound(null, origin.x, origin.y, origin.z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.6F, 1.25F);
    }

    private static void convertNearbyFire(ServerLevel level, BlockPos center) {
        int r = SOUL_FIRE_RADIUS;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-r, -r, -r), center.offset(r, r, r))) {
            if (pos.distSqr(center) > r * r || !level.hasChunkAt(pos)) continue;
            if (level.getBlockState(pos).is(Blocks.FIRE)) {
                level.setBlock(pos, Blocks.SOUL_FIRE.defaultBlockState(), 3);
            }
        }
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
        for (Vec3 direction : burst.directions()) {
            Vec3 pos = burst.origin().add(direction.scale(SPEED * age));
            Vec3 previous = burst.origin().add(direction.scale(SPEED * Math.max(0, age - 1)));
            if (age % 1 == 0) {
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.x, pos.y, pos.z, 7, 0.19, 0.25, 0.19, 0.02);
                level.sendParticles(ParticleTypes.SMOKE, pos.x, pos.y + 0.25, pos.z, 2, 0.12, 0.12, 0.12, 0.01);
            }
            AABB contact = new AABB(previous, pos).inflate(0.5);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, contact,
                    e -> e.isAlive() && e != player && !e.isSpectator()
                    && (!(e instanceof Player other) || player.canHarmPlayer(other)))) {
                target.setSecondsOnFire(BURN_SECONDS);
                if (target instanceof Enemy) {
                    target.getPersistentData().putLong(SOUL_MARK, level.getGameTime() + BURN_SECONDS * 20L);
                }
            }
        }
        if (age % 20 == 0) {
            Vec3 pos = burst.origin().add(burst.directions()[1].scale(SPEED * age));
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
                ) {
            float multiplier = event.getEntity().isOnFire() ? 3.0F : 1.0F;
            if (event.getEntity() instanceof Enemy && event.getEntity().getPersistentData().getLong(SOUL_MARK)
                    > event.getEntity().level().getGameTime()) multiplier *= 2.0F;
            event.setAmount(event.getAmount() * multiplier);
        }
    }
}
