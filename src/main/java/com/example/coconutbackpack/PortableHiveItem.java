package com.example.coconutbackpack;

import java.util.UUID;
import java.util.Map;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class PortableHiveItem extends Item {
    public PortableHiveItem(Properties properties) { super(properties); }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if(player instanceof ServerPlayer p)HiveNetwork.send(p,true,"");
        return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
    }

    static void toggle(ServerPlayer p) {
        {
            BeeOwnershipData data = BeeOwnershipData.get(p.serverLevel());
            UUID owner = p.getUUID();
            if (!data.recalled(owner) && data.stored(owner).isEmpty()) {
                data.setRecalled(owner, true);
                BeeSpecialAbilities.recall(p);
                for (ServerLevel world : p.getServer().getAllLevels()) {
                    for (UUID id : data.ids(owner)) {
                        Entity e = world.getEntity(id);
                        if (e instanceof CompanionBee bee && bee.ownedBy(p) && bee.isAlive()) {
                            data.store(bee);
                            bee.discard();
                        }
                    }
                }
                p.displayClientMessage(Component.literal("Hive: " + data.stored(owner).size() + "/" + data.count(owner) + " bees recalled"), true);
                p.playNotifySound(SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 1.0F, 1.0F);
            } else {
                data.setRecalled(owner, false);
                int released=0;
                for (Map.Entry<UUID, CompoundTag> entry : data.stored(owner).entrySet()) {
                    CompanionBee bee = CoconutBackpackMod.COMPANION_BEE.get().create(p.serverLevel());
                    if (bee == null) continue;
                    bee.load(entry.getValue().copy());
                    bee.setUUID(entry.getKey());
                    if (!bee.ownedBy(p)) continue;
                    boolean spawned = false;
                    for (int i=0;i<16;i++) {
                        double angle = i * Math.PI / 8;
                        Vec3 v = p.position().add(Math.cos(angle)*1.8, 1.0, Math.sin(angle)*1.8);
                        bee.moveTo(v.x,v.y,v.z,p.getYRot(),0);
                        if (p.serverLevel().noCollision(bee) && p.serverLevel().addFreshEntity(bee)) {
                            spawned = true;
                            break;
                        }
                    }
                    if (spawned) { data.unstore(owner, entry.getKey()); released++; }
                }
                BeeSpecialAbilities.refreshGifted(p);
                p.displayClientMessage(Component.literal("Hive: " + released + " released, " + data.stored(owner).size() + " stored"), true);
                p.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 1.0F, 1.0F);
            }
            p.getCooldowns().addCooldown(CoconutBackpackMod.PORTABLE_HIVE.get(), 10);
        }
    }

    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Right-click to open the hive manager.").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Recall bees to use Royal Jelly or diamonds in the hive.").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Bee buffs are disabled while recalled.").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Storage is linked to your player, not the item.").withStyle(ChatFormatting.GRAY));
    }
}
