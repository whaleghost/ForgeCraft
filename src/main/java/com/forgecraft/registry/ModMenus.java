package com.forgecraft.registry;

import com.forgecraft.ForgeCraft;
import com.forgecraft.menu.AnvilMenu;
import com.forgecraft.menu.BrickFurnaceMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 菜单注册表。客户端屏幕在 {@code ForgeCraftClient} 里挂到菜单上。
 */
public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, ForgeCraft.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<BrickFurnaceMenu>> BRICK_FURNACE =
            MENUS.register("brick_furnace", () -> IMenuTypeExtension.create(BrickFurnaceMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<AnvilMenu>> ANVIL =
            MENUS.register("anvil", () -> IMenuTypeExtension.create(AnvilMenu::new));

    private ModMenus() {
    }

    public static void register(IEventBus modBus) {
        MENUS.register(modBus);
    }
}
