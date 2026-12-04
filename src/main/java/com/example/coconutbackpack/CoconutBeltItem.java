package com.example.coconutbackpack;
import java.util.List;
import java.util.UUID;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

public final class CoconutBeltItem extends ArmorItem {
    private static final UUID LUCK=UUID.fromString("82a451c0-3012-47a2-8b2e-c75ae0f88101");
    private static final UUID SPEED=UUID.fromString("82a451c0-3012-47a2-8b2e-c75ae0f88102");
    public CoconutBeltItem(ArmorMaterial material, Type type, Properties properties){super(material,type,properties);}
    @Override public Multimap<Attribute,AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot){
        var base=super.getDefaultAttributeModifiers(slot);
        if(slot!=EquipmentSlot.LEGS)return base;
        return ImmutableMultimap.<Attribute,AttributeModifier>builder().putAll(base)
            .put(Attributes.LUCK,new AttributeModifier(LUCK,"Coconut Belt luck",2,AttributeModifier.Operation.ADDITION))
            .put(Attributes.MOVEMENT_SPEED,new AttributeModifier(SPEED,"Coconut Belt speed",.10,AttributeModifier.Operation.MULTIPLY_TOTAL)).build();
    }
    @Override public String getArmorTexture(ItemStack stack,Entity entity,EquipmentSlot slot,String type){
        return "coconutbackpack:textures/models/armor/coconut_belt_layer_2.png";
    }
    @Override public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer){
        consumer.accept(new net.minecraftforge.client.extensions.common.IClientItemExtensions(){
            private net.minecraft.client.model.HumanoidModel<net.minecraft.world.entity.LivingEntity> model;
            @Override public net.minecraft.client.model.HumanoidModel<?> getHumanoidArmorModel(net.minecraft.world.entity.LivingEntity entity,ItemStack stack,EquipmentSlot slot,net.minecraft.client.model.HumanoidModel<?> original){
                if(model==null)model=CoconutBeltModel.create();
                return model;
            }
        });
    }
    @Override public void appendHoverText(ItemStack stack,Level level,List<Component> tooltip,TooltipFlag flag){
        super.appendHoverText(stack,level,tooltip,flag);
        tooltip.add(Component.literal("+2 Luck, +15% mining speed, +10% movement speed").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Combo Coconuts: collect 6 bee ability tokens").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Catch up to 3 falling coconuts: +25% mining speed and colorless bee damage per catch for 30s").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Per catch: heal 1 heart, +10% speed, 10% damage reduction, +15% colorless bee flight speed").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Perfect combo: +1 Fortune on eligible ores").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Cooldown: 60s after combo ends").withStyle(ChatFormatting.GRAY));
    }
}
