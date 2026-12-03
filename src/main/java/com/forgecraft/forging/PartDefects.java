package com.forgecraft.forging;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * 件上的缺陷，照 docs/锻打与强化.md §3.5 的三种结局。
 *
 * <p>淬火失败与未回火会一直跟着这件，不因后来放冷而消失；
 * 过烧也是既成事实：温度掉回来了，料也回不去了，淬火照样必败。
 */
public record PartDefects(boolean quenchFailed, boolean untempered, boolean burnt) {
    public static final PartDefects NONE = new PartDefects(false, false, false);

    public static final Codec<PartDefects> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("quench_failed", false).forGetter(PartDefects::quenchFailed),
            Codec.BOOL.optionalFieldOf("untempered", false).forGetter(PartDefects::untempered),
            Codec.BOOL.optionalFieldOf("burnt", false).forGetter(PartDefects::burnt)
    ).apply(instance, PartDefects::new));

    /** 有没有任何一种缺陷；没有就不往悬停里写。 */
    public boolean any() {
        return quenchFailed || untempered || burnt;
    }
}
