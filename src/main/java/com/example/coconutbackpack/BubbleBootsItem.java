package com.example.coconutbackpack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;

public final class BubbleBootsItem extends ArmorItem {
    private static final UUID SPEED_ID = UUID.fromString("e5c4db60-ec5c-42d2-8dc6-5591a4245628");
    public BubbleBootsItem(ArmorMaterial material, Type type, Properties properties) {
        super(material, type, properties);
    }

    @Override public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        Multimap<Attribute, AttributeModifier> base = super.getDefaultAttributeModifiers(slot);
        if (slot != EquipmentSlot.FEET) return base;
        return ImmutableMultimap.<Attribute, AttributeModifier>builder().putAll(base)
                .put(Attributes.MOVEMENT_SPEED, new AttributeModifier(SPEED_ID,
                        "Bubble Boots speed", 0.25, AttributeModifier.Operation.MULTIPLY_TOTAL)).build();
    }

    @Override public int getEnchantmentLevel(ItemStack stack, Enchantment enchantment) {
        int base = super.getEnchantmentLevel(stack, enchantment);
        return enchantment == Enchantments.DEPTH_STRIDER ? Math.max(3, base) : base;
    }

    @Override public Map<Enchantment, Integer> getAllEnchantments(ItemStack stack) {
        Map<Enchantment, Integer> result = new HashMap<>(super.getAllEnchantments(stack));
        result.merge(Enchantments.DEPTH_STRIDER, 3, Math::max);
        return result;
    }

    @Override public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return "coconutbackpack:textures/models/armor/bubble_boots_layer_1.png";
    }

    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.literal("Built-in Depth Strider III; +25% movement speed").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Blue bees: +10% damage to slowed enemies").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Bubble Trail: walking creates a collectible bubble every 4s").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Collect bubbles: Slowness II in 5 blocks for 4s").withStyle(ChatFormatting.GRAY));
    }
}
