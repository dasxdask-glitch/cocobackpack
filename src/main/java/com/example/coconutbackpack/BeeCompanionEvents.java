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
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=CoconutBackpackMod.MODID)
public final class BeeCompanionEvents {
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
        if (!honeycomb && !jelly) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        ServerLevel level = p.serverLevel();
        if (bee instanceof CompanionBee pet) {
            if (!pet.ownedBy(p)) {
                p.displayClientMessage(Component.literal("This bee belongs to someone else."), true);
                return;
            }
            if (!jelly) return;
            pet.reroll();
            if (!p.getAbilities().instabuild) stack.shrink(1);
            p.displayClientMessage(Component.literal("Royal Jelly: " + pet.kind().label), true);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pet.getX(), pet.getY()+0.5, pet.getZ(), 12, 0.3,0.3,0.3,0);
        } else if (honeycomb) {
            CompanionBee pet = CoconutBackpackMod.COMPANION_BEE.get().create(level);
            if (pet == null) return;
            pet.moveTo(bee.getX(), bee.getY(), bee.getZ(), bee.getYRot(), bee.getXRot());
            pet.bind(p);
            if (!level.addFreshEntity(pet)) return;
            bee.discard();
            if (!p.getAbilities().instabuild) stack.shrink(1);
            p.displayClientMessage(Component.literal("You tamed a Basic Bee!"), true);
            level.sendParticles(ParticleTypes.HEART, pet.getX(), pet.getY()+0.5, pet.getZ(), 8, 0.3,0.3,0.3,0);
        } else p.displayClientMessage(Component.literal("Tame this bee with honeycomb first."), true);
    }
}
