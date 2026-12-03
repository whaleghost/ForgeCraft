package com.forgecraft.registry;

import com.forgecraft.ForgeCraft;
import com.forgecraft.forging.ForgePartData;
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
 */
public final class ModComponents {
    public static final DeferredRegister<DataComponentType<?>> COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, ForgeCraft.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ForgePartData>> FORGE_PART =
            COMPONENTS.register("forge_part", () -> DataComponentType.<ForgePartData>builder()
                    .persistent(ForgePartData.CODEC)
                    .networkSynchronized(ForgePartData.STREAM_CODEC)
                    .build());

    private ModComponents() {
    }

    public static void register(IEventBus modBus) {
        COMPONENTS.register(modBus);
    }
}
