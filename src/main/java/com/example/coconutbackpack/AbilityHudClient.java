package com.example.coconutbackpack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = CoconutBackpackMod.MODID, value = Dist.CLIENT)
public final class AbilityHudClient {
    private static AbilityHudNetwork.Status status = new AbilityHudNetwork.Status(0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0);

    public static void update(AbilityHudNetwork.Status next) {
        status = next;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        status = new AbilityHudNetwork.Status(0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0);
    }

    @SubscribeEvent
    public static void mining(net.minecraftforge.event.entity.player.PlayerEvent.BreakSpeed e) {
        Minecraft mc=Minecraft.getInstance();
        if (mc.player != null && e.getEntity()==mc.player && e.getEntity().level().isClientSide)
            e.setNewSpeed(e.getNewSpeed()*(1+status.miningPercent()/100F));
    }

    private static String seconds(int ticks) {
        int s = (ticks + 19) / 20;
        return s >= 60 ? String.format("%d:%02d", s/60, s%60) : s + "s";
    }

    @SubscribeEvent
    public static void render(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.player.isSpectator()) return;
        GuiGraphics g = event.getGuiGraphics();
        int right = event.getWindow().getGuiScaledWidth() - 8;
        boolean coconut = mc.player.getItemBySlot(EquipmentSlot.CHEST).is(CoconutBackpackMod.COCONUT_BACKPACK.get());
        boolean demon = mc.player.getItemBySlot(EquipmentSlot.HEAD).is(CoconutBackpackMod.DEMON_MASK.get());
        boolean scythe = mc.player.getInventory().contains(new ItemStack(CoconutBackpackMod.DARK_SCYTHE.get()))
                || mc.player.getMainHandItem().is(CoconutBackpackMod.DARK_SCYTHE.get())
                || mc.player.getOffhandItem().is(CoconutBackpackMod.DARK_SCYTHE.get());

        boolean star = demon || status.starActive() > 0 || status.starCooldown() > 0;
        boolean blue=mc.player.getItemBySlot(EquipmentSlot.HEAD).is(CoconutBackpackMod.DIAMOND_MASK.get());
        boolean tide=mc.player.getInventory().contains(new ItemStack(CoconutBackpackMod.TIDE_POPPER.get())) || mc.player.getMainHandItem().is(CoconutBackpackMod.TIDE_POPPER.get()) || mc.player.getOffhandItem().is(CoconutBackpackMod.TIDE_POPPER.get()) || status.tideCooldown()>0;
        boolean belt=mc.player.getItemBySlot(EquipmentSlot.LEGS).is(CoconutBackpackMod.COCONUT_BELT.get());
        int rows = (coconut || status.coconutCooldown() > 0 ? 1 : 0)
                + (demon || status.demonCooldown() > 0 ? 1 : 0)
                + (scythe || status.scytheCooldown() > 0 ? 1 : 0) + (star ? 1 : 0) + (blue ? 2 : 0) + (tide ? 1 : 0) + (belt ? 1 : 0);
        int y = Math.max(8, event.getWindow().getGuiScaledHeight() - 8 - (rows * 30 - 4));

        if (coconut || status.coconutCooldown() > 0) {
            String detail = status.coconutActive() > 0 ? "Active: " + seconds(status.coconutActive())
                    : status.coconutCooldown() > 0 ? "Cooldown: " + seconds(status.coconutCooldown()) : "Ready";
            draw(g, mc.font, right, y, "Coconut Backpack", detail, 0xD5A36A);
            y += 30;
        }
        if (demon || status.demonCooldown() > 0) {
            String detail = status.demonActive() > 0 ? "Fire X: " + seconds(status.demonActive())
                    : status.demonCooldown() > 0 ? "Cooldown: " + seconds(status.demonCooldown())
                    : "Hits: " + status.demonHits() + "/25";
            draw(g, mc.font, right, y, "Demon Mask", detail, 0xFF6555);
            y += 30;
        }
        if (scythe || status.scytheCooldown() > 0) {
            String detail = status.scytheCooldown() > 0 ? "Cooldown: " + seconds(status.scytheCooldown()) : "Ready";
            draw(g, mc.font, right, y, "Dark Scythe", detail, 0xFF4545);
            y += 30;
        }
        if (star) {
            String detail = status.starActive() > 0 ? seconds(status.starActive()) + " | +" + (Math.min(15, status.starBurning())*2) + "%"
                    : status.starCooldown() > 0 ? "Cooldown: " + seconds(status.starCooldown())
                    : "Tokens: " + status.starHits() + "/20";
            draw(g, mc.font, right, y, "Scorching Star", detail, 0xFFB32C);
            y += 30;
        }
        if(blue){
            String detail=status.popActive()>0 ? "Active: "+seconds(status.popActive()) : status.popCooldown()>0 ? "Cooldown: "+seconds(status.popCooldown()) : "Tokens: "+status.popCount()+"/20";
            draw(g,mc.font,right,y,"Pop Star",detail,0x55DFFF);y+=30;
            String drain=status.drainCooldown()>0?"Cooldown: "+seconds(status.drainCooldown()):"Tokens: "+status.drainCount()+"/30";
            draw(g,mc.font,right,y,"Diamond Drain",drain,0xA8F5FF);y+=30;
        }
        if(tide){draw(g,mc.font,right,y,"Tide Popper",status.tideCooldown()>0?"Cooldown: "+seconds(status.tideCooldown()):"Ready",0x55A9FF);y+=30;}
        if(belt){
            String detail=status.beltActive()>0 ? "Combo: "+seconds(status.beltActive())+" +"+(status.beltCombo()*CoconutBeltEvents.COMBO_PERCENT)+"%" : status.beltCombo()<0 ? "Catch: "+(-status.beltCombo()-1)+"/3" : status.beltCooldown()>0 ? "Cooldown: "+seconds(status.beltCooldown()) : "Tokens: "+status.beltCount()+"/6";
            draw(g,mc.font,right,y,"Coconut Belt",detail,0xC5A36C);
        }
    }

    private static void draw(GuiGraphics g, Font font, int right, int y, String name, String detail, int accent) {
        int left = right - 112;
        g.fill(left, y, right, y + 26, 0xB0101010);
        g.fill(left, y, left + 2, y + 26, 0xFF000000 | accent);
        g.drawString(font, name, left + 6, y + 4, accent, true);
        g.drawString(font, detail, left + 6, y + 15, 0xFFFFFF, true);
    }
}
