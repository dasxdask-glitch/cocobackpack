package com.example.coconutbackpack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = CoconutBackpackMod.MODID)
public final class DemonMaskEvents {
    private static final Map<UUID, State> STATES = new HashMap<>();
    private static final int HITS = 25;
    private static final double RADIUS = 5.0;
    private static final double IGNITION_RADIUS = 10.0;
    private static final int ABILITY_TICKS = 160; // 8 seconds
    private static final int BURN_SECONDS = 8;
    private static final int COOLDOWN_TICKS = 600; // 30 seconds after Fire X ends
    private static final SoundEvent[] SOUNDS = {
        SoundEvents.BLAZE_AMBIENT, SoundEvents.BLAZE_HURT,
        SoundEvents.BLAZE_SHOOT, SoundEvents.BLAZE_SHOOT, SoundEvents.BLAZE_AMBIENT
    };
    private static final int[] BEATS = {0, 5, 10, 13, 20};

    private static class State {
        int hits;
        int animation = -1;
        int cooldownTicks;
        boolean queued;
        boolean casting;
        int chargedTarget = -1;
        int chargedTick = -1;
    }

    private static boolean wears(Player player) {
        return player.getItemBySlot(EquipmentSlot.HEAD).is(CoconutBackpackMod.DEMON_MASK.get());
    }

    // AttackEntityEvent runs before vanilla consumes the melee attack charge.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onAttack(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !wears(player)) return;
        State state = STATES.computeIfAbsent(player.getUUID(), ignored -> new State());
        state.chargedTarget = -1;
        state.chargedTick = -1;
        var item = player.getMainHandItem().getItem();
        if (event.getTarget() instanceof Enemy && (item instanceof SwordItem || item instanceof AxeItem || item instanceof TridentItem)
                && player.getAttackStrengthScale(0.5F) >= 1.0F) {
            state.chargedTarget = event.getTarget().getId();
            state.chargedTick = player.tickCount;
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent event) {
        if (event.getEntity().level().isClientSide || event.getAmount() <= 0.0F) return;
        if (event.getSource().getEntity() instanceof ServerPlayer player && wears(player)) {
            State state = STATES.computeIfAbsent(player.getUUID(), ignored -> new State());
            event.setAmount(event.getAmount() * 1.10F);
            boolean charged = state.chargedTarget == event.getEntity().getId()
                    && state.chargedTick == player.tickCount
                    && event.getSource().getDirectEntity() == player
                    && event.getSource().is(DamageTypes.PLAYER_ATTACK);
            if (charged) {
                state.chargedTarget = -1;
                state.chargedTick = -1;
            }
            if (charged && !state.casting && !state.queued && state.animation < 0 && state.cooldownTicks <= 0
                    && event.getEntity() instanceof Enemy) {
                if (++state.hits >= HITS) {
                    state.hits = 0;
                    state.queued = true;
                }
            }
        } else if (event.getSource().getEntity() instanceof CompanionBee bee && bee.kind().red() && BeeCompanionEvents.ownerOf(bee) instanceof ServerPlayer owner && wears(owner)) {
            event.setAmount(event.getAmount() * 1.25F);
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        State state = STATES.get(player.getUUID());
        if (!wears(player) || !player.isAlive()) {
            if (state != null) {
                state.hits = 0;
                state.queued = false;
                state.animation = -1;
                if (state.cooldownTicks > 0) state.cooldownTicks--;
                else STATES.remove(player.getUUID());
            }
            return;
        }
        ServerLevel level = player.serverLevel();
        if (state == null) {
            state = new State();
            STATES.put(player.getUUID(), state);
        }
        if (state.animation < 0 && state.cooldownTicks > 0) {
            state.cooldownTicks--;
        }
        if (player.tickCount % 3 == 0) {
            double yaw = Math.toRadians(player.getYHeadRot());
            double x = Math.cos(yaw) * 0.33;
            double z = Math.sin(yaw) * 0.33;
            double y = player.getEyeY() + 0.31;
            level.sendParticles(ParticleTypes.FLAME, player.getX() + x, y, player.getZ() + z, 2, 0.025, 0.06, 0.025, 0.015);
            level.sendParticles(ParticleTypes.FLAME, player.getX() - x, y, player.getZ() - z, 2, 0.025, 0.06, 0.025, 0.015);
        }
        if (state.queued) {
            state.queued = false;
            state.animation = 0;
            state.cooldownTicks = COOLDOWN_TICKS;
            state.casting = true;
            try {
                for (LivingEntity nearby : level.getEntitiesOfClass(LivingEntity.class,
                        player.getBoundingBox().inflate(IGNITION_RADIUS),
                        entity -> entity instanceof Enemy && entity.isAlive())) {
                    if (nearby.distanceToSqr(player) <= IGNITION_RADIUS * IGNITION_RADIUS) {
                        nearby.setSecondsOnFire(BURN_SECONDS);
                        nearby.addEffect(new MobEffectInstance(MobEffects.WITHER, ABILITY_TICKS, 1), player);
                    }
                }
                for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(RADIUS),
                        entity -> entity instanceof Enemy && entity.isAlive())) {
                    double dx = mob.getX() - player.getX();
                    double dz = mob.getZ() - player.getZ();
                    if (dx * dx + dz * dz <= RADIUS * RADIUS && Math.abs(Math.abs(dx) - Math.abs(dz)) <= 0.9) {
                        mob.hurt(player.damageSources().playerAttack(player), 6.0F);
                        mob.setSecondsOnFire(BURN_SECONDS);
                    }
                }
            } finally {
                state.casting = false;
            }
        }
        if (state.animation >= 0) {
            int tick = state.animation++;
            for (int i = 0; i < BEATS.length; i++) {
                if (tick % 40 == BEATS[i]) level.playSound(null, player.blockPosition(), SOUNDS[i], SoundSource.PLAYERS, 0.8F, 0.9F + i * 0.08F);
            }
            if (tick % 2 == 0) {
                for (int step = -17; step <= 17; step++) {
                    double d = step * RADIUS / (17.0 * Math.sqrt(2.0));
                    level.sendParticles(ParticleTypes.FLAME, player.getX()+d, player.getY()+0.2, player.getZ()+d, 2, 0.07, 0.08, 0.07, 0.015);
                    level.sendParticles(ParticleTypes.FLAME, player.getX()+d, player.getY()+0.2, player.getZ()-d, 2, 0.07, 0.08, 0.07, 0.015);
                }
            }
            if (state.animation >= ABILITY_TICKS) state.animation = -1;
        }
    }

    public static int cooldown(Player player) {
        State state = STATES.get(player.getUUID());
        return state == null ? 0 : state.cooldownTicks;
    }

    public static int active(Player player) {
        State state = STATES.get(player.getUUID());
        return state == null || state.animation < 0 ? 0 : Math.max(0, ABILITY_TICKS - state.animation);
    }

    public static int hits(Player player) {
        State state = STATES.get(player.getUUID());
        return state == null ? 0 : state.queued ? HITS : state.hits;
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        STATES.remove(event.getEntity().getUUID());
    }
}
