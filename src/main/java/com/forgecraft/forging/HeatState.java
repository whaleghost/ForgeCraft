package com.forgecraft.forging;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/**
 * 件此刻的火候词，照 docs/材料.md §1 的六个状态。
 *
 * <p>它只回答“现在能不能动手”：温度落在可锻带、可淬带、晾火带，还是已经过热、过烧。
 * 颜色是相对的，温度才是绝对的——同一个橙，对铁是正好，对钻石也是正好。
 * 这里只把当前温度翻成词与色，不改温度。
 */
public enum HeatState implements StringRepresentable {
    /** 低于可淬下沿：打不动，也淬不上。 */
    COLD("cold", ChatFormatting.GRAY),
    /** 在可淬带里：入水。 */
    QUENCHABLE("quenchable", ChatFormatting.DARK_AQUA),
    /** 夹在可锻与可淬之间：只等，不碰。 */
    AIR_COOLING("air_cooling", ChatFormatting.GOLD),
    /** 在可锻带里：敲。 */
    FORGEABLE("forgeable", ChatFormatting.RED),
    /** 过了可锻上限、还没到过烧线：停手，等它落回来。 */
    OVERHEATED("overheated", ChatFormatting.YELLOW),
    /** 过了过烧线：废了。 */
    BURNT("burnt", ChatFormatting.WHITE);

    private final String name;
    private final ChatFormatting color;

    HeatState(String name, ChatFormatting color) {
        this.name = name;
        this.color = color;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** 悬停里那个词：冷、可淬、晾火、可锻、过热、过烧。 */
    public Component displayName() {
        return Component.translatable("heat.forgecraft." + name);
    }

    /** 与状态色最近的聊天颜色；件上的状态色见 docs/材料.md §1。 */
    public ChatFormatting color() {
        return color;
    }

    /**
     * 按料自己的带子判当前温度落在哪一档。
     *
     * <p>边界：可锻上限（出炉）算可锻，过烧线算过烧；
     * 两带相接处（如铁 900）先判可锻，再判可淬。
     */
    public static HeatState of(ForgeMaterial material, int temperature) {
        if (temperature >= material.overburn()) {
            return BURNT;
        }
        if (temperature > material.forgeHigh()) {
            return OVERHEATED;
        }
        if (temperature >= material.forgeLow()) {
            return FORGEABLE;
        }
        if (temperature > material.quenchHigh()) {
            // 只有两条带不相接的料才可能落在这里：晾火。
            return AIR_COOLING;
        }
        if (temperature >= material.quenchLow()) {
            return QUENCHABLE;
        }
        return COLD;
    }
}
