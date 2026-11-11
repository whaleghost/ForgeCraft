package com.forgecraft.registry;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import com.forgecraft.ForgeCraft;
import com.forgecraft.block.ForgeAnvilBlock;
import com.forgecraft.core.ForgeAnvilTier;

public final class ModBlocks {
    private ModBlocks() {
    }

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ForgeCraft.MOD_ID);

    public static final DeferredBlock<ForgeAnvilBlock> CRUDE_FORGE_ANVIL = register("crude_forge_anvil", ForgeAnvilTier.CRUDE);
    public static final DeferredBlock<ForgeAnvilBlock> STEEL_FORGE_ANVIL = register("steel_forge_anvil", ForgeAnvilTier.STEEL);
    public static final DeferredBlock<ForgeAnvilBlock> DWARF_FORGE_ANVIL = register("dwarf_forge_anvil", ForgeAnvilTier.DWARF);
    public static final DeferredBlock<ForgeAnvilBlock> METEORIC_FORGE_ANVIL = register("meteoric_forge_anvil", ForgeAnvilTier.METEORIC);
    public static final DeferredBlock<ForgeAnvilBlock> DRAGONFLAME_FORGE_ANVIL = register("dragonflame_forge_anvil", ForgeAnvilTier.DRAGONFLAME);

    public static final DeferredItem<BlockItem> CRUDE_FORGE_ANVIL_ITEM = ModItems.ITEMS.registerSimpleBlockItem("crude_forge_anvil", CRUDE_FORGE_ANVIL);
    public static final DeferredItem<BlockItem> STEEL_FORGE_ANVIL_ITEM = ModItems.ITEMS.registerSimpleBlockItem("steel_forge_anvil", STEEL_FORGE_ANVIL);
    public static final DeferredItem<BlockItem> DWARF_FORGE_ANVIL_ITEM = ModItems.ITEMS.registerSimpleBlockItem("dwarf_forge_anvil", DWARF_FORGE_ANVIL);
    public static final DeferredItem<BlockItem> METEORIC_FORGE_ANVIL_ITEM = ModItems.ITEMS.registerSimpleBlockItem("meteoric_forge_anvil", METEORIC_FORGE_ANVIL);
    public static final DeferredItem<BlockItem> DRAGONFLAME_FORGE_ANVIL_ITEM = ModItems.ITEMS.registerSimpleBlockItem("dragonflame_forge_anvil", DRAGONFLAME_FORGE_ANVIL);

    public static final DeferredBlock<com.forgecraft.block.ForgeHearthBlock> FORGE_HEARTH =
            BLOCKS.register("forge_hearth", () -> new com.forgecraft.block.ForgeHearthBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(3.5F, 6.0F)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.STONE)
                    .lightLevel(state -> state.getValue(com.forgecraft.block.ForgeHearthBlock.LIT) ? 13 : 0)));

    public static final DeferredBlock<com.forgecraft.block.BellowsBlock> BELLOWS =
            BLOCKS.register("bellows", () -> new com.forgecraft.block.BellowsBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)));

    public static final DeferredBlock<com.forgecraft.block.QuenchBarrelBlock> QUENCH_BARREL =
            BLOCKS.register("quench_barrel", () -> new com.forgecraft.block.QuenchBarrelBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.5F)
                    .sound(SoundType.WOOD)));

    public static final DeferredItem<BlockItem> FORGE_HEARTH_ITEM = ModItems.ITEMS.registerSimpleBlockItem("forge_hearth", FORGE_HEARTH);
    public static final DeferredItem<BlockItem> BELLOWS_ITEM = ModItems.ITEMS.registerSimpleBlockItem("bellows", BELLOWS);
    public static final DeferredItem<BlockItem> QUENCH_BARREL_ITEM = ModItems.ITEMS.registerSimpleBlockItem("quench_barrel", QUENCH_BARREL);

    private static DeferredBlock<ForgeAnvilBlock> register(String name, ForgeAnvilTier tier) {
        return BLOCKS.register(name, () -> new ForgeAnvilBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(5.0F, 1200.0F)
                .requiresCorrectToolForDrops()
                .sound(SoundType.ANVIL), tier));
    }

    public static void register(net.neoforged.bus.api.IEventBus bus) {
        BLOCKS.register(bus);
    }
}