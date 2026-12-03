package com.forgecraft.forging;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;

/**
 * 件身上带的东西，照 docs/锻打与强化.md §3.0 的组件表。
 *
 * <p>料、温度、回炉次数、件态、成色、缺陷与种子都挂在这一份数据上；
 * 名字只由料与件型拼成，之后所有变化都进这里，不进名字。
 * 成色在淬火前只是累积，不写数字，所以 {@link PartState#isQuenched()} 之前不认它。
 *
 * <p>件型不在数据里：七个件型各注册一件物品，型是物品的身份；料才是可以换的那一层。
 */
public record ForgePartData(
        ForgeMaterial material,
        int temperature,
        int reforgeCount,
        PartState state,
        int quality,
        PartDefects defects,
        long seed
) {
    /** 常温；件从炉里拿出来之前就是这个数。 */
    public static final int AMBIENT = 20;
    /** 温度上限：龙焰钢的过烧线是 1750，留一点头。 */
    public static final int MAX_TEMPERATURE = 2000;

    public static final Codec<ForgePartData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ForgeMaterial.CODEC.fieldOf("material").forGetter(ForgePartData::material),
            Codec.INT.optionalFieldOf("temperature", AMBIENT).forGetter(ForgePartData::temperature),
            Codec.INT.optionalFieldOf("reforge", 0).forGetter(ForgePartData::reforgeCount),
            PartState.CODEC.optionalFieldOf("state", PartState.IN_FORGE).forGetter(ForgePartData::state),
            Codec.INT.optionalFieldOf("quality", 0).forGetter(ForgePartData::quality),
            PartDefects.CODEC.optionalFieldOf("defects", PartDefects.NONE).forGetter(ForgePartData::defects),
            Codec.LONG.optionalFieldOf("seed", 0L).forGetter(ForgePartData::seed)
    ).apply(instance, ForgePartData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, ForgePartData> STREAM_CODEC =
            ByteBufCodecs.fromCodecWithRegistries(CODEC);

    public ForgePartData {
        material = material == null ? ForgeMaterial.IRON : material;
        temperature = Mth.clamp(temperature, 0, MAX_TEMPERATURE);
        reforgeCount = Math.max(0, reforgeCount);
        state = state == null ? PartState.IN_FORGE : state;
        quality = Math.max(0, quality);
        defects = defects == null ? PartDefects.NONE : defects;
    }

    /** 一件还没有来历的新件：铁、常温、回炉 0、在锻。 */
    public static ForgePartData blank() {
        return blank(ForgeMaterial.IRON);
    }

    public static ForgePartData blank(ForgeMaterial material) {
        return new ForgePartData(material, AMBIENT, 0, PartState.IN_FORGE, 0, PartDefects.NONE, 0L);
    }

    /** 此刻的火候词；只读温度，不改温度。 */
    public HeatState heatState() {
        return HeatState.of(material, temperature);
    }

    /** 成色揭晓了没有：淬火之后才写数字。 */
    public boolean qualityRevealed() {
        return state.isQuenched();
    }

    public ForgePartData withTemperature(int newTemperature) {
        return new ForgePartData(material, newTemperature, reforgeCount, state, quality, defects, seed);
    }

    public ForgePartData withState(PartState newState) {
        return new ForgePartData(material, temperature, reforgeCount, newState, quality, defects, seed);
    }

    /**
     * 回火完了：件态转成品件，温度落回常温；成色、缺陷与种子原样留着。
     *
     * <p>只改件态——淬火失败、过烧这些既成事实不因回火消失
     * （docs/锻打与强化.md §3.4：“回火是预防，不是补救”）。
     */
    public ForgePartData tempered() {
        return new ForgePartData(material, AMBIENT, reforgeCount, PartState.FINISHED, quality, defects, seed);
    }

    public ForgePartData withQuality(int newQuality) {
        return new ForgePartData(material, temperature, reforgeCount, state, newQuality, defects, seed);
    }

    public ForgePartData withDefects(PartDefects newDefects) {
        return new ForgePartData(material, temperature, reforgeCount, state, quality, newDefects, seed);
    }
}
