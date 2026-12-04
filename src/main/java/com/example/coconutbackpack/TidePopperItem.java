package com.example.coconutbackpack;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
public final class TidePopperItem extends SwordItem {
    public static final int SURGE_COOLDOWN=140;
    public TidePopperItem(Properties properties) { super(Tiers.NETHERITE,4,-2.6F,properties.durability(3000)); }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack=player.getItemInHand(hand);
        if(player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(stack);
        if(player instanceof ServerPlayer p) { BlueGearEvents.wave(p); p.getCooldowns().addCooldown(this,SURGE_COOLDOWN); }
        return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
    }
    @Override public InteractionResult useOn(UseOnContext context) {
        Player p=context.getPlayer();
        return p==null?InteractionResult.PASS:use(context.getLevel(),p,context.getHand()).getResult();
    }
    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack,level,tooltip,flag);
        tooltip.add(Component.literal("+85% melee damage to slowed targets").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Right-click: Tide Surge (1.5 damage, 5 blocks, Slowness I 3s)").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Cooldown: 7s; creates a bubble").withStyle(ChatFormatting.GRAY));
    }
}
