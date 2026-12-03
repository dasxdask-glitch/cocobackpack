package com.example.coconutbackpack;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = CoconutBackpackMod.MODID)
public class CoconutBackpackEvents {
    private static final int INVULNERABILITY_TICKS = 100; // 5 seconds at 20 TPS
    private static final int COOLDOWN_TICKS = 1200;       // 60 seconds
    private static final Map<UUID, PlayerState> STATES = new ConcurrentHashMap<>();

    private static final class PlayerState {
        int activeTicks;
        int cooldownTicks;
        int elapsed;
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        Player player = event.player;
        UUID id = player.getUUID();
        PlayerState state = STATES.computeIfAbsent(id, ignored -> new PlayerState());

        if (state.cooldownTicks > 0) state.cooldownTicks--;
        if (state.activeTicks > 0) {
            state.activeTicks--;
            state.elapsed++;
            if (state.elapsed == 6) playNote(player, SoundEvents.NOTE_BLOCK_CHIME.value(), 1.15F);
            if (state.elapsed == 12) playNote(player, SoundEvents.NOTE_BLOCK_PLING.value(), 1.35F);
        }

        if (player instanceof ServerPlayer && state.activeTicks <= 0 && state.cooldownTicks <= 0
                && player.getHealth() > 0.0F
                && player.getHealth() <= player.getMaxHealth() * 0.05F
                && player.getItemBySlot(EquipmentSlot.CHEST).is(CoconutBackpackMod.COCONUT_BACKPACK.get())) {
            state.activeTicks = INVULNERABILITY_TICKS;
            state.cooldownTicks = COOLDOWN_TICKS;
            state.elapsed = 0;
            playNote(player, SoundEvents.NOTE_BLOCK_BELL.value(), 0.9F);
        }

        if (state.activeTicks == 0 && state.cooldownTicks == 0) STATES.remove(id, state);
    }

    @SubscribeEvent
    public static void onPlayerAttacked(LivingAttackEvent event) {
        if (event.getEntity() instanceof Player player) {
            PlayerState state = STATES.get(player.getUUID());
            if (state != null && state.activeTicks > 0) event.setCanceled(true);
        }
    }

    private static void playNote(Player player, net.minecraft.sounds.SoundEvent sound, float pitch) {
        player.level().playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 1.0F, pitch);
    }
}
