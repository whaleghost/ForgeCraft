package com.forgecraft.event;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import com.forgecraft.ForgeCraft;
import com.forgecraft.data.ForgeRulesReloadListener;
import com.forgecraft.data.MaterialReloadListener;

@EventBusSubscriber(modid = ForgeCraft.MOD_ID)
public final class ForgeServerEvents {
    private ForgeServerEvents() {
    }

    @SubscribeEvent
    static void addReloadListeners(AddReloadListenerEvent event) {
        event.addListener(MaterialReloadListener.INSTANCE);
        event.addListener(ForgeRulesReloadListener.INSTANCE);
    }
}
