package com.forgecraft.registry;

import com.forgecraft.ForgeCraft;
import com.forgecraft.forging.ForgePartData;
import com.forgecraft.forging.StockHeat;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 数据组件注册表。
 *
 * <p>件身上只挂一份 {@code forgecraft:forge_part}：料、温度、回炉次数、件态、成色、
 * 缺陷与种子都在里面（见 {@link ForgePartData}）。件型不进组件——七个件型各是一件物品。
 *
 * <p>料（铁锭、金锭、钻石、下界合金锭这些原版物品）另挂 {@code forgecraft:stock_heat}：
 * 温度与测量时刻，见 {@link StockHeat}。料与件的温度是两份账，别混。
 */
public final class ModComponents {
    public static final DeferredRegister<DataComponentType<?>> COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, ForgeCraft.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ForgePartData>> FORGE_PART =
            COMPONENTS.register("forge_part", () -> DataComponentType.<ForgePartData>builder()
                    .persistent(ForgePartData.CODEC)
                    .networkSynchronized(ForgePartData.STREAM_CODEC)
                    .build());

    /** 料身上的温度：温度 + 测量时刻，见 {@link StockHeat}。 */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<StockHeat>> STOCK_HEAT =
            COMPONENTS.register("stock_heat", () -> DataComponentType.<StockHeat>builder()
                    .persistent(StockHeat.CODEC)
                    .networkSynchronized(StockHeat.STREAM_CODEC)
                    .build());

    private ModComponents() {
    }

    public static void register(IEventBus modBus) {
        COMPONENTS.register(modBus);
    }
}
