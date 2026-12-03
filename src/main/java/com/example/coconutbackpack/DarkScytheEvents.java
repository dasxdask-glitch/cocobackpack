package com.example.coconutbackpack;

import net.minecraft.world.entity.player.Player;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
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
    private static final Map<UUID, FlameRow> FLAMES = new HashMap<>();

    private record FlameRow(ResourceKey<Level> dimension, Vec3[] positions, long expiresAt) {}

    public static void spawnFlames(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        double yaw = Math.toRadians(player.getYRot());
        Vec3 forward = new Vec3(-Math.sin(yaw), 0.0, Math.cos(yaw));
        Vec3 sideways = new Vec3(Math.cos(yaw), 0.0, Math.sin(yaw));
        Vec3 center = player.position().add(forward.scale(2.5)).add(0.0, 0.15, 0.0);
        Vec3[] positions = {center.add(sideways.scale(-1.35)), center, center.add(sideways.scale(1.35))};
        FLAMES.put(player.getUUID(), new FlameRow(level.dimension(), positions, level.getGameTime() + FLAME_TICKS));
        level.playSound(null, center.x, center.y, center.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.0F, 0.85F);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.6F, 1.25F);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        FlameRow row = FLAMES.get(player.getUUID());
        if (row == null) return;
        ServerLevel level = player.serverLevel();
        if (!row.dimension().equals(level.dimension()) || !player.isAlive() || level.getGameTime() >= row.expiresAt()) {
            FLAMES.remove(player.getUUID());
            return;
        }
        long time = level.getGameTime();
        for (Vec3 pos : row.positions()) {
            if (time % 2 == 0) {
                level.sendParticles(ParticleTypes.FLAME, pos.x, pos.y + 0.55, pos.z, 7, 0.23, 0.38, 0.23, 0.025);
                level.sendParticles(ParticleTypes.SMOKE, pos.x, pos.y + 0.8, pos.z, 2, 0.12, 0.15, 0.12, 0.01);
            }
            AABB contact = new AABB(pos.x - 0.5, pos.y - 0.2, pos.z - 0.5, pos.x + 0.5, pos.y + 1.5, pos.z + 0.5);
            for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, contact,
                    e -> e.isAlive() && e instanceof Enemy)) {
                mob.setSecondsOnFire(BURN_SECONDS);
            }
        }
        if (time % 20 == 0) {
            Vec3 pos = row.positions()[1];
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
