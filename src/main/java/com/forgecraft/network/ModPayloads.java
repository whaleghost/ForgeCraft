package com.forgecraft.network;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import com.forgecraft.ForgeCraft;
import com.forgecraft.menu.ForgeActionPayload;

@EventBusSubscriber(modid = ForgeCraft.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class ModPayloads {
    private ModPayloads() {
    }

    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(ForgeActionPayload.TYPE, ForgeActionPayload.STREAM_CODEC, ForgeActionPayload::handle);
    }
}
