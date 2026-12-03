package com.forgecraft.forging;

import com.mojang.serialization.Codec;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/**
 * 件走到哪一步了，照 docs/锻打与强化.md §3.0 的件态表。
 *
 * <p>件态不进名字：板料定型之后名字只变一次（板料 → 剑刃），
 * 之后不管是待淬、待回火还是成品件，都写在这个组件里。
 */
public enum PartState implements StringRepresentable {
    /** 在锻：第一锤之后、锤击还没打完。 */
    IN_FORGE("in_forge", ChatFormatting.GRAY),
    /** 待淬：形收好了，等温度落到可淬带。 */
    TO_QUENCH("to_quench", ChatFormatting.DARK_AQUA),
    /** 待回火：淬完了，还差炉边那 10 秒。 */
    TO_TEMPER("to_temper", ChatFormatting.GOLD),
    /** 成品件：淬过、回过火，可以组装。 */
    FINISHED("finished", ChatFormatting.YELLOW),
    /** 裂片：锤打裂了，只能重熔回料。 */
    CRACKED("cracked", ChatFormatting.DARK_RED);

    public static final Codec<PartState> CODEC = StringRepresentable.fromEnum(PartState::values);

    private final String name;
    private final ChatFormatting color;

    PartState(String name, ChatFormatting color) {
        this.name = name;
        this.color = color;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public Component displayName() {
        return Component.translatable("part_state.forgecraft." + name);
    }

    public ChatFormatting color() {
        return color;
    }

    /** 淬过了没有：淬火那一刻起，成色才写数字（docs/强化.md §1）。 */
    public boolean isQuenched() {
        return this == TO_TEMPER || this == FINISHED;
    }
}
