package com.example.coconutbackpack;

import java.util.*;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.*;
import net.minecraft.world.level.storage.loot.parameters.*;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.LootModifier;

public final class BeeFortuneLoot extends LootModifier {
    public static final Codec<BeeFortuneLoot> CODEC=RecordCodecBuilder.create(inst->codecStart(inst).apply(inst,BeeFortuneLoot::new));
    private static final Set<String> ORES=Set.of("coal_ore","deepslate_coal_ore","iron_ore","deepslate_iron_ore","copper_ore","deepslate_copper_ore","gold_ore","deepslate_gold_ore","redstone_ore","deepslate_redstone_ore","lapis_ore","deepslate_lapis_ore","diamond_ore","deepslate_diamond_ore","emerald_ore","deepslate_emerald_ore","nether_gold_ore","nether_quartz_ore");
    public BeeFortuneLoot(LootItemCondition[] conditions){super(conditions);}
    @Override public Codec<BeeFortuneLoot> codec(){return CODEC;}
    @Override protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot,LootContext ctx){
        if(loot.isEmpty()||!(ctx.getParamOrNull(LootContextParams.THIS_ENTITY) instanceof ServerPlayer p))return loot;
        var id=ctx.getQueriedLootTableId();
        if(id==null||!id.getNamespace().equals("minecraft")||!id.getPath().startsWith("blocks/")||!ORES.contains(id.getPath().substring(7)))return loot;
        ItemStack tool=ctx.getParamOrNull(LootContextParams.TOOL);
        var state=ctx.getParamOrNull(LootContextParams.BLOCK_STATE);
        var origin=ctx.getParamOrNull(LootContextParams.ORIGIN);
        if(tool==null||tool.isEmpty()||state==null||origin==null||ctx.hasParam(LootContextParams.EXPLOSION_RADIUS)
                ||EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH,tool)>0)return loot;
        int bonus=ExtraBeeAbilities.fortune(p);
        if(bonus<=0)return loot;
        ItemStack copy=tool.copy();
        var ench=new HashMap<>(EnchantmentHelper.getEnchantments(copy));
        ench.put(Enchantments.BLOCK_FORTUNE,EnchantmentHelper.getItemEnchantmentLevel(Enchantments.BLOCK_FORTUNE,tool)+bonus);
        EnchantmentHelper.setEnchantments(ench,copy);
        LootParams params=new LootParams.Builder(p.serverLevel())
                .withParameter(LootContextParams.BLOCK_STATE,state)
                .withParameter(LootContextParams.ORIGIN,origin)
                .withParameter(LootContextParams.TOOL,copy)
                .withParameter(LootContextParams.THIS_ENTITY,p)
                .withLuck(ctx.getLuck()).create(LootContextParamSets.BLOCK);
        ObjectArrayList<ItemStack> result=new ObjectArrayList<>();
        p.getServer().getLootData().getLootTable(id).getRandomItemsRaw(params,result::add);
        return result.isEmpty()?loot:result;
    }
}
