package com.example.coconutbackpack;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import java.util.function.Supplier;

@Mod.EventBusSubscriber(modid = CoconutBackpackMod.MODID)
public final class AbilityHudNetwork {
    private static final String VERSION = "6";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(CoconutBackpackMod.MODID, "ability_hud"),
            () -> VERSION, VERSION::equals, VERSION::equals);

    public static void register() {
        CHANNEL.messageBuilder(Status.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Status::encode)
                .decoder(Status::decode)
                .consumerMainThread(Status::handle)
                .add();
    }

    public record Status(int coconutCooldown, int coconutActive, int demonCooldown,
                         int demonActive, int demonHits, int scytheCooldown, int starActive, int starCooldown, int starHits, int starBurning, int miningPercent, int popCount, int popActive, int popCooldown, int tideCooldown, int beltCount, int beltCombo, int beltActive, int beltCooldown, int drainCount, int drainCooldown) {
        public void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(coconutCooldown);
            buf.writeVarInt(coconutActive);
            buf.writeVarInt(demonCooldown);
            buf.writeVarInt(demonActive);
            buf.writeVarInt(demonHits);
            buf.writeVarInt(scytheCooldown);
            buf.writeVarInt(starActive);
            buf.writeVarInt(starCooldown);
            buf.writeVarInt(starHits);
            buf.writeVarInt(starBurning);
            buf.writeVarInt(miningPercent);
            buf.writeVarInt(popCount);
            buf.writeVarInt(popActive);
            buf.writeVarInt(popCooldown);
            buf.writeVarInt(tideCooldown);
            buf.writeVarInt(beltCount);
            buf.writeVarInt(beltCombo);
            buf.writeVarInt(beltActive);
            buf.writeVarInt(beltCooldown);
            buf.writeVarInt(drainCount);
            buf.writeVarInt(drainCooldown);
        }
        public static Status decode(FriendlyByteBuf buf) {
            return new Status(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                    buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
        }
        public static void handle(Status status, Supplier<NetworkEvent.Context> context) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> AbilityHudClient.update(status));
            context.get().setPacketHandled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
                || player.tickCount % 5 != 0) return;
        Item scythe = CoconutBackpackMod.DARK_SCYTHE.get();
        int remaining = Math.round(player.getCooldowns().getCooldownPercent(scythe, 0.0F)
                * DarkScytheEvents.FLAME_TICKS);
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Status(
                CoconutBackpackEvents.cooldown(player), CoconutBackpackEvents.active(player),
                DemonMaskEvents.cooldown(player), DemonMaskEvents.active(player),
                DemonMaskEvents.hits(player), remaining,
                ScorchingStarEvents.active(player), ScorchingStarEvents.cooldown(player),
                ScorchingStarEvents.hits(player), ScorchingStarEvents.burning(player), ExtraBeeAbilities.miningPercent(player), BlueGearEvents.popCount(player), BlueGearEvents.popActive(player), BlueGearEvents.popCooldown(player), Math.round(player.getCooldowns().getCooldownPercent(CoconutBackpackMod.TIDE_POPPER.get(),0)*TidePopperItem.SURGE_COOLDOWN), CoconutBeltEvents.count(player), CoconutBeltEvents.combo(player), CoconutBeltEvents.active(player), CoconutBeltEvents.cooldown(player), DiamondDrain.count(player), DiamondDrain.cooldown(player)));
    }
}
