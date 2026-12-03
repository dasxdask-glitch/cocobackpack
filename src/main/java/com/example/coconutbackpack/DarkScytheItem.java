package com.example.coconutbackpack;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public final class DarkScytheItem extends SwordItem {
    public DarkScytheItem(Properties properties) {
        // Base player attack 1 + diamond tier 3 + sword bonus 3 = 7.
        // Base player attack speed 4 - 2.6 = 1.4.
        super(Tiers.DIAMOND, 3, -2.6F, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.literal("+200% damage to burning targets").withStyle(ChatFormatting.RED));
    }
}
