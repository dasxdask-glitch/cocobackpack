package com.example.coconutbackpack;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=CoconutBackpackMod.MODID)
public final class BeeCompanionEvents {
    static final int MAX_BEES = 10;
    private record Assist(java.util.UUID target, net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension,long until){}
    private static final java.util.Map<java.util.UUID,Assist> ASSIST=new java.util.HashMap<>();
    private static boolean validTarget(ServerPlayer p,net.minecraft.world.entity.LivingEntity e){
        if(e==p||!e.isAlive()||e.isSpectator()||p.isAlliedTo(e))return false;
        if(e instanceof CompanionBee b&&b.ownedBy(p))return false;
        if(e instanceof TamableAnimal b&&b.isTame()&&p.getUUID().equals(b.getOwnerUUID()))return false;
        if(e instanceof net.minecraft.world.entity.player.Player other)
            return p.getServer().isPvpAllowed()&&p.canHarmPlayer(other)&&!other.getAbilities().invulnerable;
        return true;
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void onOwnerDamage(net.minecraftforge.event.entity.living.LivingDamageEvent e){
        if(e.getAmount()>0&&e.getSource().getEntity() instanceof ServerPlayer p&&validTarget(p,e.getEntity()))
            ASSIST.put(p.getUUID(),new Assist(e.getEntity().getUUID(),p.serverLevel().dimension(),p.serverLevel().getGameTime()+300));
    }
    static net.minecraft.world.entity.LivingEntity assistTarget(ServerPlayer p){
        Assist a=ASSIST.get(p.getUUID());
        if(a==null)return null;
        if(a.until()<=p.serverLevel().getGameTime()||!a.dimension().equals(p.serverLevel().dimension())){ASSIST.remove(p.getUUID());return null;}
        Entity e=p.serverLevel().getEntity(a.target());
        if(e instanceof net.minecraft.world.entity.LivingEntity living&&validTarget(p,living)&&living.distanceToSqr(p)<=576)return living;
        ASSIST.remove(p.getUUID());return null;
    }
    @SubscribeEvent public static void onLogout(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e){ASSIST.remove(e.getEntity().getUUID());}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel level && event.getEntity() instanceof CompanionBee pet
                && pet.ownerId() != null) {
            BeeOwnershipData data = BeeOwnershipData.get(level);
            data.add(pet.ownerId(), pet.getUUID());
            if (data.recalled(pet.ownerId())) {
                data.store(pet);
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof CompanionBee pet && pet.level() instanceof ServerLevel level
                && pet.ownerId() != null) {
            BeeOwnershipData.get(level).remove(pet.ownerId(), pet.getUUID());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void protectOwnedBee(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof CompanionBee bee) || bee.ownerId() == null) return;
        Entity attacker = event.getSource().getEntity();
        Entity direct = event.getSource().getDirectEntity();
        if ((attacker != null && bee.ownerId().equals(attacker.getUUID()))
                || (direct != null && bee.ownerId().equals(direct.getUUID()))) {
            event.setCanceled(true);
        }
    }

    static void playHatchSound(ServerPlayer p, CompanionBee.Kind kind) {
        switch (kind.rarity) {
            case "Common" -> p.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS,0.8F,1F);
            case "Rare" -> p.playNotifySound(SoundEvents.NOTE_BLOCK_PLING.value(),SoundSource.PLAYERS,1F,1.3F);
            case "Epic" -> p.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(),SoundSource.PLAYERS,1F,1.2F);
            case "Legendary" -> p.playNotifySound(SoundEvents.PLAYER_LEVELUP,SoundSource.PLAYERS,1F,1.2F);
            default -> p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,SoundSource.PLAYERS,1F,1F);
        }
    }

    public static Entity ownerOf(Entity entity) {
        if (entity instanceof CompanionBee bee) return bee.owner();
        if (entity instanceof TamableAnimal pet && pet.isTame()) return pet.getOwner();
        return null;
    }

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof Bee bee)) return;
        ItemStack stack = event.getItemStack();
        boolean honeycomb = stack.is(Items.HONEYCOMB);
        boolean jelly = stack.is(CoconutBackpackMod.ROYAL_JELLY.get());
        boolean diamond = stack.is(Items.DIAMOND) && bee instanceof CompanionBee;
        boolean eventStar=stack.is(Items.NETHER_STAR) && bee instanceof CompanionBee && stack.hasCustomHoverName();
        if (!honeycomb && !jelly && !diamond && !eventStar) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        ServerLevel level = p.serverLevel();
        if (bee instanceof CompanionBee pet) {
            if (!pet.ownedBy(p)) {
                p.displayClientMessage(Component.literal("This bee belongs to someone else."), true);
                return;
            }
            if(eventStar){
                String name=stack.getHoverName().getString().trim();
                var chosen=java.util.Arrays.stream(CompanionBee.Kind.values()).filter(k->k.rarity.equals("Event")&&k.label.equalsIgnoreCase(name)).findFirst();
                if(chosen.isEmpty()){p.displayClientMessage(Component.literal("Name the Nether Star after an Event bee in an anvil."),true);return;}
                if(pet.kind()==chosen.get()){p.displayClientMessage(Component.literal("Already this bee!"),true);return;}
                pet.eventBee(chosen.get());if(!p.getAbilities().instabuild)stack.shrink(1);
                playHatchSound(p,pet.kind());p.displayClientMessage(Component.literal("Event Bee: "+pet.kind().label),true);
                BeeSpecialAbilities.refreshGifted(p);return;
            }
            if (honeycomb) {
                if (pet.kind() == CompanionBee.Kind.BASIC) {
                    p.displayClientMessage(Component.literal("This bee is already a Basic Bee."), true);
                    return;
                }
                if (!p.isShiftKeyDown()) {
                    p.displayClientMessage(Component.literal("Sneak + right-click with honeycomb to reset this bee to Basic (removes gifted status)."), true);
                    return;
                }
                pet.resetToBasic();
                if (!p.getAbilities().instabuild) stack.shrink(1);
                playHatchSound(p, pet.kind());
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pet.getX(), pet.getY()+0.5, pet.getZ(), 4, 0.3,0.3,0.3,0);
                p.displayClientMessage(Component.literal("Reset to Basic Bee! Mythic pity unchanged."), true);
                return;
            }
            if (diamond) {
                if (pet.gifted()) {
                    p.displayClientMessage(Component.literal("This bee is already gifted!"), true);
                    return;
                }
                if (!p.getAbilities().instabuild) stack.shrink(1);
                BeeOwnershipData gifting = BeeOwnershipData.get(level);
                boolean success = pet.getRandom().nextInt(100) < gifting.giftedChance(p.getUUID());
                gifting.recordDiamond(p.getUUID(), success);
                if (success) {
                    pet.gift();
                    p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1, 1.25F);
                    level.sendParticles(ParticleTypes.END_ROD, pet.getX(), pet.getY()+0.4, pet.getZ(), 8, 0.4,0.4,0.4,0.03);
                    p.displayClientMessage(Component.literal("Gifted " + pet.kind().label + "! " + BeeSpecialAbilities.bonusLabel(pet.kind()) + " | Gifted pity reset!"), true);
                    BeeSpecialAbilities.refreshGifted(p);
                } else p.displayClientMessage(Component.literal("Not gifted | Next chance: "
                        + gifting.giftedChance(p.getUUID()) + "% (" + gifting.giftedMisses(p.getUUID()) + " misses)"), true);
                return;
            }
            if (!jelly) return;
            BeeOwnershipData pity = BeeOwnershipData.get(level);
            boolean mythic = pet.reroll(pity.mythicChance(p.getUUID()));
            pity.recordJelly(p.getUUID(), mythic);
            playHatchSound(p, pet.kind());
            if (!p.getAbilities().instabuild) stack.shrink(1);
            p.displayClientMessage(Component.literal("Royal Jelly: " + pet.kind().label
                    + (mythic ? " | Mythic pity reset!" : String.format(java.util.Locale.ROOT,
                    " | Next Mythic: %.2f%% (%d misses)", pity.mythicChance(p.getUUID()) / 100.0,
                    pity.mythicMisses(p.getUUID())))), true);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pet.getX(), pet.getY()+0.5, pet.getZ(), 4, 0.3,0.3,0.3,0);
        } else if (honeycomb) {
            BeeOwnershipData ownership = BeeOwnershipData.get(level);
            if (ownership.recalled(p.getUUID())) {
                p.displayClientMessage(Component.literal("Release your hive before taming another bee."), true);
                return;
            }
            if (ownership.count(p.getUUID()) >= MAX_BEES) {
                p.displayClientMessage(Component.literal("Your bee limit is full ("+ownership.count(p.getUUID())+"/"+MAX_BEES+")."), true);
                return;
            }
            CompanionBee pet = CoconutBackpackMod.COMPANION_BEE.get().create(level);
            if (pet == null) return;
            pet.moveTo(bee.getX(), bee.getY(), bee.getZ(), bee.getYRot(), bee.getXRot());
            pet.bind(p);
            if (!level.addFreshEntity(pet)) return;
            ownership.add(p.getUUID(), pet.getUUID());
            bee.discard();
            playHatchSound(p, pet.kind());
            if (!p.getAbilities().instabuild) stack.shrink(1);
            p.displayClientMessage(Component.literal("You tamed a Basic Bee! (" + ownership.count(p.getUUID()) + "/"+MAX_BEES+")"), true);
            level.sendParticles(ParticleTypes.HEART, pet.getX(), pet.getY()+0.5, pet.getZ(), 3, 0.3,0.3,0.3,0);
        } else p.displayClientMessage(Component.literal("Tame this bee with honeycomb first."), true);
    }
}
