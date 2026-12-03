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
 *
 * <p>每个状态带两套色：{@link #color()} 是悬停词的聊天色；{@link #rgb()} 是料
 * （以及将来接渲染的件）身上涂的状态色（docs/材料.md §1 的六色表）。
 * 绝对火色另在 {@link HeatColor}，炉门那把尺子用那套，料不用。
 */
public enum HeatState implements StringRepresentable {
    /** 低于可淬下沿：打不动，也淬不上。 */
    COLD("cold", ChatFormatting.GRAY, 0x3C4048),
    /** 在可淬带里：入水。 */
    QUENCHABLE("quenchable", ChatFormatting.DARK_AQUA, 0x2E7EA6),
    /** 夹在可锻与可淬之间：只等，不碰。 */
    AIR_COOLING("air_cooling", ChatFormatting.GOLD, 0xA87F2E),
    /** 在可锻带里：敲。 */
    FORGEABLE("forgeable", ChatFormatting.RED, 0xF2701A),
    /** 过了可锻上限、还没到过烧线：停手，等它落回来。 */
    OVERHEATED("overheated", ChatFormatting.YELLOW, 0xFFC61A),
    /** 过了过烧线：废了。 */
    BURNT("burnt", ChatFormatting.WHITE, 0xFFFFFF);

    private final String name;
    private final ChatFormatting color;
    /** 状态色：docs/材料.md §1 的六色表，改色先改文档。 */
    private final int rgb;

    HeatState(String name, ChatFormatting color, int rgb) {
        this.name = name;
        this.color = color;
        this.rgb = rgb;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** 悬停里那个词：冷、可淬、晾火、可锻、过热、过烧。 */
    public Component displayName() {
        return Component.translatable("heat.forgecraft." + name);
    }

    /** 悬停词的聊天颜色；状态色见 {@link #rgb()} 与 docs/材料.md §1。 */
    public ChatFormatting color() {
        return color;
    }

    /** 状态色，RGB；料的顶点染色取这个值。 */
    public int rgb() {
        return rgb;
    }

    /** 状态色，不透明 ARGB，给渲染用。 */
    public int argb() {
        return 0xFF000000 | rgb;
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
