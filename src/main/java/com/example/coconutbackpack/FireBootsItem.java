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

public final class FireBootsItem extends ArmorItem {
    private static final UUID SPEED_ID = UUID.fromString("e5c4db60-ec5c-42d2-8dc6-5591a4245628");
    public FireBootsItem(ArmorMaterial material, Type type, Properties properties) {
        super(material, type, properties);
    }

    @Override public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        Multimap<Attribute, AttributeModifier> base = super.getDefaultAttributeModifiers(slot);
        if (slot != EquipmentSlot.FEET) return base;
        return ImmutableMultimap.<Attribute, AttributeModifier>builder().putAll(base)
                .put(Attributes.MOVEMENT_SPEED, new AttributeModifier(SPEED_ID,
                        "Fire Boots speed", 0.25, AttributeModifier.Operation.MULTIPLY_TOTAL)).build();
    }

    @Override public int getEnchantmentLevel(ItemStack stack, Enchantment enchantment) {
        int base = super.getEnchantmentLevel(stack, enchantment);
        return enchantment == Enchantments.FIRE_PROTECTION ? Math.max(4, base) : base;
    }

    @Override public Map<Enchantment, Integer> getAllEnchantments(ItemStack stack) {
        Map<Enchantment, Integer> result = new HashMap<>(super.getAllEnchantments(stack));
        result.merge(Enchantments.FIRE_PROTECTION, 4, Math::max);
        return result;
    }

    @Override public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return "coconutbackpack:textures/models/armor/fire_boots_layer_1.png";
    }

    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.literal("Built-in Fire Protection IV; +25% movement speed").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Red bees: +10% damage to burning enemies").withStyle(ChatFormatting.RED));
        tooltip.add(Component.literal("Flame Trail: always active while walking or running").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Trail lasts 3s and ignites hostile mobs for 6s").withStyle(ChatFormatting.GRAY));
    }
}
