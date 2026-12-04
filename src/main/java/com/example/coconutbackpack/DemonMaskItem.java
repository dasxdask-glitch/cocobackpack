package com.example.coconutbackpack;

import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

public class DemonMaskItem extends ArmorItem {
    public DemonMaskItem(ArmorMaterial material, Type type, Properties properties) {
        super(material, type, properties);
    }

    @Override
    public int getEnchantmentLevel(ItemStack stack, Enchantment enchantment) {
        int base = super.getEnchantmentLevel(stack, enchantment);
        return enchantment == Enchantments.FIRE_PROTECTION ? Math.max(3, base) : base;
    }

    @Override
    public Map<Enchantment, Integer> getAllEnchantments(ItemStack stack) {
        Map<Enchantment, Integer> result = new HashMap<>(super.getAllEnchantments(stack));
        result.merge(Enchantments.FIRE_PROTECTION, 3, Math::max);
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.literal("Built-in Fire Protection III").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Red bees: +25% damage").withStyle(ChatFormatting.RED));
        tooltip.add(Component.literal("Player: +10% damage").withStyle(ChatFormatting.RED));
        tooltip.add(Component.literal("Fire X: 25 fully charged melee hits (8s, 5 blocks)").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Ignites and applies Wither II to monsters within 10 blocks").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Cooldown: 30 seconds after Fire X").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Scorching Star: collect 20 red bee ability tokens; lasts 20s").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Resistance I, red bees +15%, +2% damage per nearby burning mob (max +30%)").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Scorching Star cooldown: 5 minutes").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return "coconutbackpack:textures/models/armor/demon_layer_1.png";
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private HumanoidModel<LivingEntity> mask;
            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack,
                    EquipmentSlot slot, HumanoidModel<?> original) {
                if (mask == null) mask = DemonMaskModel.create();
                return mask;
            }
        });
    }
}
