package com.forgecraft.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import com.forgecraft.ForgeCraft;
import com.forgecraft.menu.ForgeAnvilMenu;

public final class ModMenus {
    private ModMenus() {
    }

    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, ForgeCraft.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<ForgeAnvilMenu>> FORGE_ANVIL =
            MENUS.register("forge_anvil", () -> new MenuType<>(ForgeAnvilMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static void register(net.neoforged.bus.api.IEventBus bus) {
        MENUS.register(bus);
    }
}
