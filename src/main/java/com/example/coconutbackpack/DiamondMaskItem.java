package com.example.coconutbackpack;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
public final class DiamondMaskItem extends ArmorItem {
    public DiamondMaskItem(ArmorMaterial material, Type type, Properties properties) { super(material,type,properties); }
    @Override public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(new net.minecraftforge.client.extensions.common.IClientItemExtensions() {
            private net.minecraft.client.model.HumanoidModel<net.minecraft.world.entity.LivingEntity> model;
            @Override public net.minecraft.client.model.HumanoidModel<?> getHumanoidArmorModel(
                    net.minecraft.world.entity.LivingEntity entity, ItemStack stack, EquipmentSlot slot,
                    net.minecraft.client.model.HumanoidModel<?> original) {
                if(model==null)model=DiamondMaskModel.create();
                return model;
            }
        });
    }
    @Override public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return "coconutbackpack:textures/models/armor/diamond_mask_layer_1.png";
    }
    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack,level,tooltip,flag);
        tooltip.add(Component.literal("Water breathing while worn; blue bees +15% damage").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Pop Star: collect 20 blue bee ability tokens; lasts 20s").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Pop Star: +10% blue bee damage, +5% player damage to slowed enemies").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Pop Star: +50% mining, movement and blue bee flight speed").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Cooldown: 3 minutes after Pop Star").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Diamond Drain: collect 30 blue bee ability tokens").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Grants XP and grows nearby crops; scales with blue and gifted blue bees").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Diamond Drain: Slowness III for 8s within 10 blocks").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Diamond Drain cooldown: 45s").withStyle(ChatFormatting.GRAY));
    }
}
