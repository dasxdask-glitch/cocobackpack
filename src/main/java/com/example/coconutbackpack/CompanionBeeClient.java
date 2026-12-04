package com.example.coconutbackpack;
import net.minecraft.client.renderer.entity.BeeRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Bee;
import java.util.Locale;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
@Mod.EventBusSubscriber(modid=CoconutBackpackMod.MODID, bus=Mod.EventBusSubscriber.Bus.MOD, value=Dist.CLIENT)
public final class CompanionBeeClient {
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(CoconutBackpackMod.COMPANION_BEE.get(), ColoredBeeRenderer::new);
    }
    private static final class ColoredBeeRenderer extends BeeRenderer {
        ColoredBeeRenderer(EntityRendererProvider.Context context) { super(context); }
        @Override public ResourceLocation getTextureLocation(Bee bee) {
            if (bee instanceof CompanionBee companion) {
                return new ResourceLocation(CoconutBackpackMod.MODID, "textures/entity/bee/" + companion.kind().name().toLowerCase(Locale.ROOT) + ".png");
            }
            return super.getTextureLocation(bee);
        }
    }
}
