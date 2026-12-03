package com.forgecraft.registry;

import com.forgecraft.ForgeCraft;
import com.forgecraft.forging.ForgeType;
import com.forgecraft.item.ForgePartItem;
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
 *
 * <p>件（剑刃、斧刃、镐头……）七个件型各一件物品，都是单件、不可堆叠；
 * 料与状态在 {@code forgecraft:forge_part} 组件里，见 {@link ForgePartItem}。
 */
public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ForgeCraft.MODID);

    public static final DeferredItem<Item> STONE_HAMMER = ITEMS.registerItem(
            "stone_hammer",
            StoneHammerItem::new,
            new Item.Properties().durability(StoneHammerItem.MAX_DAMAGE).stacksTo(1));

    // ---- 件：七个件型，见 docs/锻打与强化.md §3.0 的类型表 ----

    /** 剑刃：武器线，石砧平打就出得了。 */
    public static final DeferredItem<ForgePartItem> SWORD_BLADE = part("sword_blade", ForgeType.SWORD_BLADE);
    /** 斧刃：武器线。 */
    public static final DeferredItem<ForgePartItem> AXE_BLADE = part("axe_blade", ForgeType.AXE_BLADE);
    /** 镐头：纯工具线的量产件。 */
    public static final DeferredItem<ForgePartItem> PICK_HEAD = part("pick_head", ForgeType.PICK_HEAD);
    /** 锄头：纯工具线的量产件。 */
    public static final DeferredItem<ForgePartItem> HOE_HEAD = part("hoe_head", ForgeType.HOE_HEAD);
    /** 锹铲：纯工具线的量产件。 */
    public static final DeferredItem<ForgePartItem> SHOVEL = part("shovel", ForgeType.SHOVEL);
    /** 甲片：甲胄线，只在锻砧上出得了。 */
    public static final DeferredItem<ForgePartItem> ARMOR_PLATE = part("armor_plate", ForgeType.ARMOR_PLATE);
    /** 砧具座：工坊件，锻砧自造路径的起点。 */
    public static final DeferredItem<ForgePartItem> ANVIL_SEAT = part("anvil_seat", ForgeType.ANVIL_SEAT);

    private ModItems() {
    }

    /** 件是单件，不堆叠；件型决定物品的身份，料与状态在组件里。 */
    private static DeferredItem<ForgePartItem> part(String name, ForgeType type) {
        return ITEMS.registerItem(name,
                properties -> new ForgePartItem(type, properties),
                new Item.Properties().stacksTo(1));
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
    }
}
