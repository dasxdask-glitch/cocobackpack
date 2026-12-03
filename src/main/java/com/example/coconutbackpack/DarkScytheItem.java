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
        // Base player attack 1 + diamond tier 3 + bonus 2 = 6 (iron sword damage).
        // Base player attack speed 4 - 2.6 = 1.4.
        super(Tiers.DIAMOND, 2, -2.6F, properties);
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
        tooltip.add(Component.literal("+200% damage to burning targets").withStyle(ChatFormatting.RED));
        tooltip.add(Component.literal("Right-click: launch three soul flames (3s)").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Ignites living targets on contact; cooldown: 6s").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Soul flame-marked monsters: extra 2x damage for 5s").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Converts nearby fire to soul fire (12 blocks)").withStyle(ChatFormatting.AQUA));
    }
}
