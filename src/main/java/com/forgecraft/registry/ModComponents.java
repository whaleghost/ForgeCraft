package com.forgecraft.registry;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import com.forgecraft.ForgeCraft;
import com.forgecraft.core.BladeCoreData;
import com.forgecraft.core.ForgeData;

public final class ModComponents {
    private ModComponents() {
    }

    public static final DeferredRegister<DataComponentType<?>> COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, ForgeCraft.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ForgeData>> FORGE_DATA =
            COMPONENTS.register("forge_data", () -> DataComponentType.<ForgeData>builder()
                    .persistent(ForgeData.CODEC)
                    .networkSynchronized(ByteBufCodecs.fromCodecWithRegistries(ForgeData.CODEC))
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BladeCoreData>> BLADE_CORE =
            COMPONENTS.register("blade_core", () -> DataComponentType.<BladeCoreData>builder()
                    .persistent(BladeCoreData.CODEC)
                    .networkSynchronized(ByteBufCodecs.fromCodecWithRegistries(BladeCoreData.CODEC))
                    .build());
}
