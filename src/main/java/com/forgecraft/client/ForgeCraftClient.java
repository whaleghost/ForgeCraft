package com.forgecraft.client;

import com.forgecraft.ForgeCraft;
import com.forgecraft.forging.HeatColor;
import com.forgecraft.forging.StockHeat;
import com.forgecraft.registry.ModBlocks;
import com.forgecraft.registry.ModMenus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/**
 * 客户端挂载点：只做客户端侧的注册（屏幕、方块与物品染色），逻辑一律留在公共代码里。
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

    /**
     * 烧热的料发红：颜色照 {@link HeatColor} 的绝对火色，500 度见红，越热越白。
     *
     * <p>料是原版物品，没有自己的物品类可改，所以走 {@code ItemColor} 的顶点染色；
     * 只在带 {@code forgecraft:stock_heat} 且真的红热时给色，冷料照常画原色。
     * 时间取客户端的世界时间，和料自己按世界时间折算的口径一致。
     */
    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> {
            if (tintIndex != 0) {
                return -1;
            }
            if (Minecraft.getInstance().level == null) {
                return -1;
            }
            float temperature = StockHeat.temperatureOf(stack, Minecraft.getInstance().level.getGameTime());
            if (temperature < HeatColor.GLOW_START) {
                return -1;
            }
            return HeatColor.argb(Math.round(temperature));
        }, Items.IRON_INGOT, Items.GOLD_INGOT, Items.NETHERITE_INGOT, Items.DIAMOND);
    }

    private ForgeCraftClient() {
    }
}
