package com.forgecraft;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import com.forgecraft.client.ForgeAnvilScreen;
import com.forgecraft.registry.ModMenus;

@Mod(value = ForgeCraft.MOD_ID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = ForgeCraft.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ForgeCraftClient {
    public ForgeCraftClient() {
    }

    @SubscribeEvent
    static void onClientSetup(FMLClientSetupEvent event) {
        ForgeCraft.LOGGER.debug("Client initialized");
    }

    @SubscribeEvent
    static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.FORGE_ANVIL.get(), ForgeAnvilScreen::new);
    }

    @SubscribeEvent
    static void registerRenderers(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(com.forgecraft.registry.ModEntities.TIME_TRAVELER.get(),
                com.forgecraft.client.TimeTravelerRenderer::new);
    }
}
