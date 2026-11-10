package com.forgecraft.core;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.resources.ResourceLocation;

/**
 * Material stats loaded from {@code data/forgecraft/forgecraft/materials/*.json}.
 *
 * @param tier      material tier (used for material jumps during reforge)
 * @param cap       forge cap of this material
 * @param heatMin   lower bound of the working heat band
 * @param heatMax   upper bound of the working heat band
 * @param heatGain  multiplier applied to heat gained per strike
 */
public record MaterialProfile(int tier, int cap, int heatMin, int heatMax, double heatGain) {
    public static final MapCodec<MaterialProfile> MAP_CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            Codec.INT.fieldOf("tier").forGetter(MaterialProfile::tier),
            Codec.INT.fieldOf("cap").forGetter(MaterialProfile::cap),
            Codec.INT.optionalFieldOf("heat_min", 40).forGetter(MaterialProfile::heatMin),
            Codec.INT.optionalFieldOf("heat_max", 80).forGetter(MaterialProfile::heatMax),
            Codec.DOUBLE.optionalFieldOf("heat_gain", 1.0D).forGetter(MaterialProfile::heatGain)
    ).apply(inst, MaterialProfile::new));

    public static final Codec<MaterialProfile> CODEC = MAP_CODEC.codec();

    public static final Codec<MaterialEntry> ENTRY_CODEC = RecordCodecBuilder.create(inst -> inst.group(
            ResourceLocation.CODEC.listOf().fieldOf("items").forGetter(MaterialEntry::items),
            MAP_CODEC.forGetter(MaterialEntry::profile)
    ).apply(inst, MaterialEntry::new));

    public record MaterialEntry(List<ResourceLocation> items, MaterialProfile profile) {
        public MaterialEntry {
            items = List.copyOf(items);
        }
    }
}
