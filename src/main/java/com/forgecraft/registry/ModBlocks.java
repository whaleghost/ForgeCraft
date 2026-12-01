package com.forgecraft.registry;

import com.forgecraft.ForgeCraft;
import com.forgecraft.block.StoneAnvilBlock;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 方块注册表。
 *
 * <p>石砧是开局第一台砧（配方见 docs/配方.md §2.2：7 块圆石摆「工」字），
 * 只有一块平面，装不上砧具，出不了活器。
 */
public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ForgeCraft.MODID);

    public static final DeferredBlock<StoneAnvilBlock> STONE_ANVIL = BLOCKS.registerBlock(
            "stone_anvil",
            StoneAnvilBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .requiresCorrectToolForDrops()
                    .strength(2.5F, 6.0F)
                    .sound(SoundType.STONE));

    public static final DeferredItem<BlockItem> STONE_ANVIL_ITEM = ModItems.ITEMS.registerItem(
            "stone_anvil",
            properties -> new BlockItem(STONE_ANVIL.get(), properties),
            new Item.Properties());

    private ModBlocks() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
    }
}
