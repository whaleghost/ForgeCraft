package com.forgecraft.forging;

import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

/**
 * 砧上能定的七种件，见 docs/锻打与强化.md §3.0 的类型表。
 *
 * <p>顺序就是界面里按钮的顺序，改这里要连文档、模型与 {@code AnvilMenu} 的按钮坐标一起改。
 *
 * <p>每种件带一个“按钮图标”：不画新贴图，直接拿原版物品的图标当轮廓。
 * 砧具座没有原版物品可借，图标留 {@code null}，由屏幕拿它自己那件物品兜底。
 */
public enum ForgeType implements StringRepresentable {
    /** 剑刃：武器的两型之一，石砧平打就出得了。 */
    SWORD_BLADE("sword_blade", Items.IRON_SWORD, 0),
    /** 斧刃：武器的两型之一，同上。 */
    AXE_BLADE("axe_blade", Items.IRON_AXE, 0),
    /** 镐头：纯工具线的量产件。 */
    PICK_HEAD("pick_head", Items.IRON_PICKAXE, 0),
    /** 锄头：纯工具线的量产件。 */
    HOE_HEAD("hoe_head", Items.IRON_HOE, 0),
    /** 锹铲：纯工具线的量产件。 */
    SHOVEL("shovel", Items.IRON_SHOVEL, 0),
    /** 甲片：甲胄线，要曲面与铆合，只有锻砧做得出来——石砧上显示为灰。 */
    ARMOR_PLATE("armor_plate", Items.IRON_CHESTPLATE, 1),
    /** 砧具座：工坊件，不成器，锻砧的自造路径就靠它。 */
    ANVIL_SEAT("anvil_seat", null, 0);

    private final String name;
    @Nullable
    private final Item icon;
    /** 能出这件的砧的最低档：0 = 石砧，1 = 锻砧。 */
    private final int minTier;

    ForgeType(String name, @Nullable Item icon, int minTier) {
        this.name = name;
        this.icon = icon;
        this.minTier = minTier;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** 按钮里画哪个原版物品；{@code null} 表示没有原版物品可借，由屏幕兜底。 */
    @Nullable
    public Item icon() {
        return icon;
    }

    public boolean isAllowedOn(int tier) {
        return tier >= minTier;
    }

    /** 按钮悬停与提示里的名字。 */
    public Component displayName() {
        return Component.translatable("gui.forgecraft.anvil.type." + name);
    }

    /** 按钮下标 → 类型；越界给 {@code null}，菜单按钮包里可能带脏数据。 */
    @Nullable
    public static ForgeType byIndex(int index) {
        ForgeType[] all = values();
        return index >= 0 && index < all.length ? all[index] : null;
    }

    public static int count() {
        return values().length;
    }
}
