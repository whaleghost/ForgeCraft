package com.forgecraft;

import com.forgecraft.recipe.VanillaRecipeBoundary;
import com.forgecraft.registry.ModBlocks;
import com.forgecraft.registry.ModItems;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

/**
 * ForgeCraft 主类。
 *
 * <p>这一版只做地基：注册方块与物品、把开局工具和石砧塞进原版工具栏。锻造、炉这些
 * 机制等玩法定稿后再往上叠。
 */
@Mod(ForgeCraft.MODID)
public final class ForgeCraft {
    public static final String MODID = "forgecraft";

    public ForgeCraft(IEventBus modBus) {
        ModBlocks.register(modBus);
        ModItems.register(modBus);
        modBus.addListener(this::addCreativeTabItems);

        NeoForge.EVENT_BUS.addListener(VanillaRecipeBoundary::onServerStarted);
        NeoForge.EVENT_BUS.addListener(VanillaRecipeBoundary::onDatapackSync);
    }

    private void addCreativeTabItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ModItems.STONE_HAMMER.get());
        }
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(ModBlocks.STONE_ANVIL_ITEM.get());
            event.accept(ModBlocks.BRICK_FURNACE_ITEM.get());
        }
    }
}
