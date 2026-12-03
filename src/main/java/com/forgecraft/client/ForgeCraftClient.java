package com.forgecraft.client;

import com.forgecraft.ForgeCraft;
import com.forgecraft.forging.HeatState;
import com.forgecraft.forging.StockHeat;
import com.forgecraft.registry.ModBlockEntities;
import com.forgecraft.registry.ModBlocks;
import com.forgecraft.registry.ModMenus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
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

    /** 砖炉炉沿上那件回火件：只画表现，账在炉门的回火格里。 */
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.BRICK_FURNACE.get(), BrickFurnaceRenderer::new);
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
     * 料按状态色上色：可淬钢青、晾火青铜、可锻赤橙、过热明黄、过烧白。
     *
     * <p>不是另画一层：原版物品渲染的 {@code ItemColor} 按 quad 给顶点乘色，
     * 等于给整件料罩一层色，底图的高光与暗部还在。颜色取 {@link HeatState#rgb()}，
     * 与炉门那把绝对火色的尺子是两套——按 docs/材料.md §1。
     * 冷料不染：常温的铁本来就是冷色，冷灰留给砧上的件。
     * 时间取客户端的世界时间，和料自己按世界时间折算的口径一致。
     */
    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> {
            ClientLevel level = Minecraft.getInstance().level;
            if (tintIndex != 0 || level == null || StockHeat.of(stack) == null) {
                return -1;
            }
            HeatState state = StockHeat.stateOf(stack, level.getGameTime());
            if (state == HeatState.COLD) {
                return -1;
            }
            // 过烧的白乘上去等于不染：白热要靠另加的一层发光/裂纹粒子，纯染色做不出来。
            return state.argb();
        }, Items.IRON_INGOT, Items.GOLD_INGOT, Items.NETHERITE_INGOT, Items.DIAMOND);
    }

    private ForgeCraftClient() {
    }
}
