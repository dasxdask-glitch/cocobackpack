package com.example.coconutbackpack;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=CoconutBackpackMod.MODID)
public final class FireBootsEvents {
    private static final Map<UUID, Trail> TRAILS = new HashMap<>();
    private record Spot(Vec3 pos, long expires) {}
    private static final class Trail {
        final ResourceKey<Level> dimension;
        final ArrayDeque<Spot> spots = new ArrayDeque<>();
        Vec3 last;
        Trail(ResourceKey<Level> dimension) { this.dimension = dimension; }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        if (!p.isAlive() || p.isSpectator() || !p.getItemBySlot(EquipmentSlot.FEET).is(CoconutBackpackMod.FIRE_BOOTS.get())) {
            TRAILS.remove(p.getUUID());
            return;
        }
        ServerLevel level = p.serverLevel();
        Trail trail = TRAILS.get(p.getUUID());
        if (trail == null || !trail.dimension.equals(level.dimension())) {
            trail = new Trail(level.dimension());
            TRAILS.put(p.getUUID(), trail);
        }
        long now = level.getGameTime();
        Vec3 current = p.position();
        if (p.onGround() && !p.isInWater() && (trail.last == null || current.distanceToSqr(trail.last) >= 0.25)) {
            trail.spots.addLast(new Spot(current, now + 60));
            trail.last = current;
            while(trail.spots.size()>48)trail.spots.removeFirst();
        }
        while (!trail.spots.isEmpty() && trail.spots.peekFirst().expires() <= now) trail.spots.removeFirst();
        if (now % 4 != 0) return;
        for (Spot spot : trail.spots) {
            Vec3 v = spot.pos();
            level.sendParticles(ParticleTypes.FLAME, v.x, v.y + 0.10, v.z, 4, 0.24, 0.12, 0.24, 0.01);
            AABB area = new AABB(v.x-0.65, v.y-0.1, v.z-0.65, v.x+0.65, v.y+1.2, v.z+0.65);
            for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, area,
                    e -> e.isAlive() && e instanceof Enemy && !p.isAlliedTo(e))) {
                mob.setSecondsOnFire(6);
            }
        }
    }

    @SubscribeEvent
    public static void damage(net.minecraftforge.event.entity.living.LivingDamageEvent e){
        if(e.getSource().getEntity() instanceof CompanionBee bee && bee.kind().red()
           && BeeCompanionEvents.ownerOf(bee) instanceof ServerPlayer p
           && p.getItemBySlot(EquipmentSlot.FEET).is(CoconutBackpackMod.FIRE_BOOTS.get())
           && e.getEntity().isOnFire())e.setAmount(e.getAmount()*1.10F);
    }
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        TRAILS.remove(event.getEntity().getUUID());
    }
}
