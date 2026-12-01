package com.forgecraft.client;

import com.forgecraft.ForgeCraft;
import com.forgecraft.registry.ModMenus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/**
 * 客户端挂载点：只做屏幕注册，逻辑一律留在公共代码里。
 *
 * <p>FML 4.0.45 把 {@code bus()} 标成待删除，但 mod 总线事件仍得靠它挂；
 * 等 NeoForge 给出替代写法再去掉这行抑制。
 */
@SuppressWarnings("removal")
@EventBusSubscriber(modid = ForgeCraft.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ForgeCraftClient {
    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.BRICK_FURNACE.get(), BrickFurnaceScreen::new);
        event.register(ModMenus.ANVIL.get(), AnvilScreen::new);
    }

    private ForgeCraftClient() {
    }
}
