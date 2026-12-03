package com.forgecraft;

import com.forgecraft.event.StockHeatEvents;
import com.forgecraft.recipe.VanillaRecipeBoundary;
import com.forgecraft.registry.ModBlockEntities;
import com.forgecraft.registry.ModBlocks;
import com.forgecraft.registry.ModComponents;
import com.forgecraft.registry.ModItems;
import com.forgecraft.registry.ModMenus;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

/**
 * ForgeCraft 主类。
 *
 * <p>这一版是锻造线的第一段地基：注册方块与物品，砖炉已经带炉膛、燃料、炉温界面、
 * 手鼓鼓风与烧料（料温跟着料走）；砧与锻打继续往上叠。
 */
@Mod(ForgeCraft.MODID)
public final class ForgeCraft {
    public static final String MODID = "forgecraft";

    public ForgeCraft(IEventBus modBus) {
        ModComponents.register(modBus);
        ModBlocks.register(modBus);
        ModItems.register(modBus);
        ModBlockEntities.register(modBus);
        ModMenus.register(modBus);
        modBus.addListener(this::addCreativeTabItems);

        NeoForge.EVENT_BUS.addListener(VanillaRecipeBoundary::onServerStarted);
        NeoForge.EVENT_BUS.addListener(VanillaRecipeBoundary::onDatapackSync);
        NeoForge.EVENT_BUS.addListener(StockHeatEvents::onItemTooltip);
        NeoForge.EVENT_BUS.addListener(StockHeatEvents::onPlayerTick);
    }

    private void addCreativeTabItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ModItems.STONE_HAMMER.get());
        }
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(ModBlocks.STONE_ANVIL_ITEM.get());
            event.accept(ModBlocks.BRICK_FURNACE_ITEM.get());
            event.accept(ModBlocks.QUENCHING_TROUGH_ITEM.get());
            event.accept(ModBlocks.HAND_DRUM_ITEM.get());
        }
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            // 七个件型，按砧上按钮的顺序摆。
            event.accept(ModItems.SWORD_BLADE.get());
            event.accept(ModItems.AXE_BLADE.get());
            event.accept(ModItems.PICK_HEAD.get());
            event.accept(ModItems.HOE_HEAD.get());
            event.accept(ModItems.SHOVEL.get());
            event.accept(ModItems.ARMOR_PLATE.get());
            event.accept(ModItems.ANVIL_SEAT.get());
        }
    }
}
