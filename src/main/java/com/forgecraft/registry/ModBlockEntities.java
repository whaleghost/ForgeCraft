package com.forgecraft.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import com.forgecraft.ForgeCraft;
import com.forgecraft.block.ForgeAnvilBlockEntity;

public final class ModBlockEntities {
    private ModBlockEntities() {
    }

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ForgeCraft.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ForgeAnvilBlockEntity>> FORGE_ANVIL =
            BLOCK_ENTITIES.register("forge_anvil", () -> BlockEntityType.Builder
                    .of((pos, state) -> new ForgeAnvilBlockEntity(ModBlockEntities.FORGE_ANVIL.get(), pos, state),
                            ModBlocks.CRUDE_FORGE_ANVIL.get(), ModBlocks.STEEL_FORGE_ANVIL.get(),
                            ModBlocks.DWARF_FORGE_ANVIL.get(), ModBlocks.METEORIC_FORGE_ANVIL.get(),
                            ModBlocks.DRAGONFLAME_FORGE_ANVIL.get())
                    .build(null));

    public static void register(net.neoforged.bus.api.IEventBus bus) {
        BLOCK_ENTITIES.register(bus);
    }
}
