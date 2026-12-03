package com.forgecraft.registry;

import com.forgecraft.ForgeCraft;
import com.forgecraft.block.BrickFurnaceBlock;
import com.forgecraft.block.HandDrumBlock;
import com.forgecraft.block.QuenchingTroughBlock;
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
 * 一块平面：平打得出短兵刃、工具与砧具座；甲胄要砧具，归锻砧。
 *
 * <p>砖炉是唯一的炉（docs/配方.md §2.3：8 块红砖块围一圈）。它是单方块的坑状工位：
 * 9 高砖沿、炉膛下沉，三种态只换炉底贴图，见 {@link BrickFurnaceBlock}。
 *
 * <p>淬火槽是自建工坊那一档的设施（docs/配方.md §2.7：5 块圆石摆「凵」字）。
 * 它是一格矮槽，装水；这一版只管存水，见 {@link QuenchingTroughBlock}。
 *
 * <p>手鼓是风箱的第一档（docs/配方.md §2.5：皮革两块加一根木棍，无序），躺在地上；
 * 放置时木嘴自动对准贴邻的砖炉，按住右键往炉里鼓风，见 {@link HandDrumBlock}。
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

    public static final DeferredBlock<BrickFurnaceBlock> BRICK_FURNACE = BLOCKS.registerBlock(
            "brick_furnace",
            BrickFurnaceBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED)
                    .requiresCorrectToolForDrops()
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.STONE)
                    .lightLevel(state -> state.getValue(BrickFurnaceBlock.STATE) == BrickFurnaceBlock.State.LIT ? 13 : 0));

    public static final DeferredBlock<QuenchingTroughBlock> QUENCHING_TROUGH = BLOCKS.registerBlock(
            "quenching_trough",
            QuenchingTroughBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .requiresCorrectToolForDrops()
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.STONE));

    public static final DeferredBlock<HandDrumBlock> HAND_DRUM = BLOCKS.registerBlock(
            "hand_drum",
            HandDrumBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BROWN)
                    .strength(0.8F, 3.0F)
                    .sound(SoundType.WOOL));

    public static final DeferredItem<BlockItem> STONE_ANVIL_ITEM = ModItems.ITEMS.registerItem(
            "stone_anvil",
            properties -> new BlockItem(STONE_ANVIL.get(), properties),
            new Item.Properties());

    public static final DeferredItem<BlockItem> BRICK_FURNACE_ITEM = ModItems.ITEMS.registerItem(
            "brick_furnace",
            properties -> new BlockItem(BRICK_FURNACE.get(), properties),
            new Item.Properties());

    public static final DeferredItem<BlockItem> QUENCHING_TROUGH_ITEM = ModItems.ITEMS.registerItem(
            "quenching_trough",
            properties -> new BlockItem(QUENCHING_TROUGH.get(), properties),
            new Item.Properties());

    public static final DeferredItem<BlockItem> HAND_DRUM_ITEM = ModItems.ITEMS.registerItem(
            "hand_drum",
            properties -> new BlockItem(HAND_DRUM.get(), properties),
            new Item.Properties());

    private ModBlocks() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
    }
}
