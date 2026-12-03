package com.example.coconutbackpack;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = CoconutBackpackMod.MODID)
public class CoconutBackpackEvents {
    private static final int INVULNERABILITY_TICKS = 200; // 10 seconds at 20 TPS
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
        boolean pendingActivation;
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        Player player = event.player;
        UUID id = player.getUUID();
        PlayerState state = STATES.computeIfAbsent(id, ignored -> new PlayerState());
        boolean wearingBackpack = player.getItemBySlot(EquipmentSlot.CHEST)
                .is(CoconutBackpackMod.COCONUT_BACKPACK.get());

        if (state.cooldownTicks > 0) state.cooldownTicks--;

        if (state.activeTicks > 0) {
            state.elapsed++;
            if (state.elapsed % NOTE_INTERVAL_TICKS == 1) {
                int noteIndex = ((state.elapsed - 1) / NOTE_INTERVAL_TICKS) % ABILITY_NOTES.length;
                playNote(player, ABILITY_NOTES[noteIndex], 0.9F + (noteIndex * 0.12F));
            }
            state.activeTicks--;
        }

        // A hit only queues activation; the health threshold is checked after the hit is applied.
        if (state.pendingActivation) {
            state.pendingActivation = false;
            if (player instanceof ServerPlayer && wearingBackpack && state.activeTicks <= 0
                    && state.cooldownTicks <= 0 && player.getHealth() > 0.0F
                    && player.getHealth() <= player.getMaxHealth() * 0.25F) {
                state.activeTicks = INVULNERABILITY_TICKS;
                state.cooldownTicks = COOLDOWN_TICKS;
                state.elapsed = 0;
                playNote(player, ABILITY_NOTES[0], 0.9F);
                player.displayClientMessage(Component.literal("Coconut Backpack cooldown: 30s"), true);
            }
        }

        // Show the remaining cooldown in the action bar once per second.
        if (wearingBackpack && state.cooldownTicks > 0 && state.cooldownTicks % 20 == 0) {
            int secondsLeft = (state.cooldownTicks + 19) / 20;
            player.displayClientMessage(
                    Component.literal("Coconut Backpack cooldown: " + secondsLeft + "s"), true);
        }

        if (state.activeTicks == 0 && state.cooldownTicks == 0 && !state.pendingActivation) {
            STATES.remove(id, state);
        }
    }

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent event) {
        // Only actual incoming damage can trigger the ability. Activation is confirmed on the next player tick.
        if (event.getEntity() instanceof Player player && event.getAmount() > 0.0F
                && player.getItemBySlot(EquipmentSlot.CHEST)
                        .is(CoconutBackpackMod.COCONUT_BACKPACK.get())) {
            PlayerState state = STATES.computeIfAbsent(player.getUUID(), ignored -> new PlayerState());
            if (state.activeTicks <= 0 && state.cooldownTicks <= 0) {
                state.pendingActivation = true;
            }
        }

        // While the ability is active, the backpack wearer deals 25% more damage.
        if (event.getSource().getEntity() instanceof Player attacker) {
            PlayerState state = STATES.get(attacker.getUUID());
            if (state != null && state.activeTicks > 0) {
                event.setAmount(event.getAmount() * 1.25F);
            }
        }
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
