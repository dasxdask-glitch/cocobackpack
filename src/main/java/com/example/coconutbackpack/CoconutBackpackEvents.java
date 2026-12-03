package com.example.coconutbackpack;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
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
    private static final int COOLDOWN_TICKS = 600;        // 30 seconds
    private static final int NOTE_INTERVAL_TICKS = 8;     // Play a note every 0.4 seconds
    private static final SoundEvent[] ABILITY_NOTES = {
            SoundEvents.NOTE_BLOCK_BELL.value(),
            SoundEvents.NOTE_BLOCK_CHIME.value(),
            SoundEvents.NOTE_BLOCK_PLING.value(),
            SoundEvents.NOTE_BLOCK_HARP.value()
    };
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
            state.elapsed++;
            if (state.elapsed % NOTE_INTERVAL_TICKS == 1) {
                int noteIndex = ((state.elapsed - 1) / NOTE_INTERVAL_TICKS) % ABILITY_NOTES.length;
                playNote(player, ABILITY_NOTES[noteIndex], 0.9F + (noteIndex * 0.12F));
            }
            state.activeTicks--;
        }

        if (player instanceof ServerPlayer && state.activeTicks <= 0 && state.cooldownTicks <= 0
                && player.getHealth() > 0.0F
                && player.getHealth() <= player.getMaxHealth() * 0.25F
                && player.getItemBySlot(EquipmentSlot.CHEST).is(CoconutBackpackMod.COCONUT_BACKPACK.get())) {
            state.activeTicks = INVULNERABILITY_TICKS;
            state.cooldownTicks = COOLDOWN_TICKS;
            state.elapsed = 0;
            playNote(player, ABILITY_NOTES[0], 0.9F);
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

    private static void playNote(Player player, SoundEvent sound, float pitch) {
        player.level().playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 1.0F, pitch);
    }
}
