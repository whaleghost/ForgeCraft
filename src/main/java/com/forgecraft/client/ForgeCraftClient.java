package com.forgecraft.client;

import com.forgecraft.ForgeCraft;
import com.forgecraft.registry.ModBlocks;
import com.forgecraft.registry.ModMenus;
import net.minecraft.client.renderer.BiomeColors;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/**
 * 客户端挂载点：只做客户端侧的注册（屏幕、方块染色），逻辑一律留在公共代码里。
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

    /**
     * 淬火槽的水面染生物群系的水色。
     *
     * <p>水那一层模型带 {@code tintindex 1}（quenching_trough_water.json），槽体不带，
     * 所以这条只落在水上。**刻意避开 0 号**：NeoForge 的破坏粒子固定按 {@code tintindex 0}
     * 取方块颜色（见 {@code IClientBlockExtensions#areBreakingParticlesTinted}，默认 true），
     * 占 0 号会让整块方块的碎屑都被染成水色。返回 -1 表示不染。
     */
    @SubscribeEvent
    public static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register(
                (state, level, pos, tintIndex) ->
                        tintIndex == 1 && level != null && pos != null ? BiomeColors.getAverageWaterColor(level, pos) : -1,
                ModBlocks.QUENCHING_TROUGH.get());
    }

    private ForgeCraftClient() {
    }
}
