package com.forgecraft.forging;

import com.mojang.serialization.Codec;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/**
 * 可锻的料：温度带、冷却速度与名字，一行一种。
 *
 * <p>数值照 docs/材料.md §1 的温度表：出炉是料进火的目标温度，也是可锻带的上限；
 * 过烧线以上不能打。铁是基准，冷却 ×1.0 = 2 °C/秒，其余按倍率乘。
 * 木石不入此表：它们不过火，也不进这套温度。
 *
 * <p>可锻带与可淬带之间可能夹着一段晾火带。钢、深岩钢、下界合金、陨铁、龙焰钢有；
 * 金、铁、钻石的两条带相接，没有这一段，颜色从可淬直接跳到可锻。
 *
 * <p>带子是数据：新料、模组料照这张表添一行，不另写一套工序。
 */
public enum ForgeMaterial implements StringRepresentable {
    /** 金：省火，料软；火一大就过烧。 */
    GOLD("gold", 800, 620, 620, 540, 900, 0.9F),
    /** 铁：基准，照现实碳钢取。 */
    IRON("iron", 1200, 900, 900, 780, 1300, 1.0F),
    /** 钢：带子窄，淬前要晾。 */
    STEEL("steel", 1250, 1000, 900, 800, 1350, 1.0F),
    /** 钻石：怕大火，宁用文火。 */
    DIAMOND("diamond", 750, 600, 600, 500, 850, 1.2F),
    /** 深岩钢：吃火，淬口宽。 */
    DEEPSLATE_STEEL("deepslate_steel", 1350, 1100, 1050, 900, 1500, 0.9F),
    /** 下界合金：火里生，冷得慢。 */
    NETHERITE("netherite", 1450, 1200, 1150, 1050, 1600, 0.75F),
    /** 陨铁：冷得极慢，火窗长。 */
    METEORITE("meteorite", 1400, 1150, 1100, 950, 1550, 0.5F),
    /** 龙焰钢：只有龙焰到得了，带子最窄。 */
    DRAGONFLAME_STEEL("dragonflame_steel", 1650, 1450, 1400, 1320, 1750, 0.6F);

    public static final Codec<ForgeMaterial> CODEC = StringRepresentable.fromEnum(ForgeMaterial::values);

    /** 铁 ×1.0 时每秒自然掉 2 °C；其余按倍率乘（docs/材料.md §1 的口径）。 */
    private static final float BASE_COOLING_PER_SECOND = 2.0F;

    private final String name;
    /** 可锻带上限 = 出炉温度。 */
    private final int forgeHigh;
    /** 可锻带下限。 */
    private final int forgeLow;
    /** 可淬带上限。 */
    private final int quenchHigh;
    /** 可淬带下限。 */
    private final int quenchLow;
    /** 过烧线：到了这里，料就废了。 */
    private final int overburn;
    /** 冷却速度，相对铁（×1.0）的倍率。 */
    private final float coolingRate;

    ForgeMaterial(String name, int forgeHigh, int forgeLow, int quenchHigh, int quenchLow,
                  int overburn, float coolingRate) {
        this.name = name;
        this.forgeHigh = forgeHigh;
        this.forgeLow = forgeLow;
        this.quenchHigh = quenchHigh;
        this.quenchLow = quenchLow;
        this.overburn = overburn;
        this.coolingRate = coolingRate;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** 料的名字，例如“铁”。 */
    public Component displayName() {
        return Component.translatable("material.forgecraft." + name);
    }

    public int forgeHigh() {
        return forgeHigh;
    }

    public int forgeLow() {
        return forgeLow;
    }

    public int quenchHigh() {
        return quenchHigh;
    }

    public int quenchLow() {
        return quenchLow;
    }

    public int overburn() {
        return overburn;
    }

    /** 冷却倍率，相对铁；铁本身是 ×1.0。 */
    public float coolingRate() {
        return coolingRate;
    }

    /** 每秒自然掉多少度；回炉的冷却倍率由件自己乘上去，这里只管料本身。 */
    public float coolingPerSecond() {
        return BASE_COOLING_PER_SECOND * coolingRate;
    }

    /** 可锻带的宽度，度。 */
    public int forgeBandWidth() {
        return forgeHigh - forgeLow;
    }

    /** 可淬带的宽度，度。 */
    public int quenchBandWidth() {
        return quenchHigh - quenchLow;
    }

    /** 两条带之间有没有晾火带；有的话，中间那截打不得也淬不得，只能等。 */
    public boolean hasAirCoolingBand() {
        return quenchHigh < forgeLow;
    }
}
