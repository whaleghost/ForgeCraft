package com.forgecraft.registry;

import com.forgecraft.ForgeCraft;
import com.forgecraft.item.StoneHammerItem;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 物品注册表。
 *
 * <p>石锤是开局第一件工具（配方见 docs/配方.md 2.1：圆石在上、木棍在下），
 * 耐久 64、每敲一次 -1。
 */
public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ForgeCraft.MODID);

    public static final DeferredItem<Item> STONE_HAMMER = ITEMS.registerItem(
            "stone_hammer",
            StoneHammerItem::new,
            new Item.Properties().durability(StoneHammerItem.MAX_DAMAGE).stacksTo(1));

    private ModItems() {
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
    }
}
