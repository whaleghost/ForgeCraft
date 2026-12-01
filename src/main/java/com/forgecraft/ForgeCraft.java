package com.forgecraft;

import com.forgecraft.recipe.VanillaRecipeBoundary;
import com.forgecraft.registry.ModItems;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

/**
 * ForgeCraft 主类。
 *
 * <p>这一版只做地基：注册物品、把开局工具塞进原版工具栏。锻造、砧、炉这些
 * 机制等玩法定稿后再往上叠。
 */
@Mod(ForgeCraft.MODID)
public final class ForgeCraft {
    public static final String MODID = "forgecraft";

    public ForgeCraft(IEventBus modBus) {
        ModItems.register(modBus);
        modBus.addListener(this::addCreativeTabItems);

        NeoForge.EVENT_BUS.addListener(VanillaRecipeBoundary::onServerStarted);
        NeoForge.EVENT_BUS.addListener(VanillaRecipeBoundary::onDatapackSync);
    }

    private void addCreativeTabItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ModItems.STONE_HAMMER.get());
        }
    }
}
