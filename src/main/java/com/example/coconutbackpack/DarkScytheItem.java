package com.example.coconutbackpack;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public final class DarkScytheItem extends SwordItem {
    public DarkScytheItem(Properties properties) {
        // Endgame base player attack: 1 + netherite tier 4 + bonus 4 = 9.
        // Base player attack speed 4 - 2.6 = 1.4.
        super(Tiers.NETHERITE, 4, -2.6F, properties.durability(3000));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(stack);
        if (player instanceof ServerPlayer serverPlayer) {
            DarkScytheEvents.spawnFlames(serverPlayer);
            player.getCooldowns().addCooldown(this, DarkScytheEvents.FLAME_TICKS);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        return use(context.getLevel(), player, context.getHand()).getResult();
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.literal("+75% damage to burning targets").withStyle(ChatFormatting.RED));
        tooltip.add(Component.literal("Right-click: launch a short flame slash (1s, 4 blocks)").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Burns hostile mobs for 2s; cooldown: 15s").withStyle(ChatFormatting.GRAY));
    }
}
