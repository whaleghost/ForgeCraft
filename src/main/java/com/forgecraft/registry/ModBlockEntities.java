package com.forgecraft.registry;

import com.forgecraft.ForgeCraft;
import com.forgecraft.block.BrickFurnaceBlockEntity;
import com.forgecraft.block.StoneAnvilBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 方块实体注册表。
 *
 * <p>砖炉的炉膛要存温度、燃料和燃烧进度，所以它不能再是纯方块。
 *
 * <p>淬火槽没有方块实体：它只有“有没有水”一个方块态，见 {@code QuenchingTroughBlock}。
 */
public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ForgeCraft.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BrickFurnaceBlockEntity>> BRICK_FURNACE =
            BLOCK_ENTITIES.register("brick_furnace",
                    () -> BlockEntityType.Builder.of(BrickFurnaceBlockEntity::new, ModBlocks.BRICK_FURNACE.get()).build(null));

    /** 石砧只存一格料/件和“打什么”，见 {@link StoneAnvilBlockEntity}。 */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StoneAnvilBlockEntity>> STONE_ANVIL =
            BLOCK_ENTITIES.register("stone_anvil",
                    () -> BlockEntityType.Builder.of(StoneAnvilBlockEntity::new, ModBlocks.STONE_ANVIL.get()).build(null));

    private ModBlockEntities() {
    }

    public static void register(IEventBus modBus) {
        BLOCK_ENTITIES.register(modBus);
    }
}
