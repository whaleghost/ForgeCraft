package com.forgecraft.core;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/**
 * One forged mark stamped on a weapon, together with its layer count (1-2).
 */
public record MarkEntry(ResourceLocation id, int layers) {
    public static final int MAX_LAYERS = 2;

    public static final Codec<MarkEntry> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            ResourceLocation.CODEC.fieldOf("id").forGetter(MarkEntry::id),
            Codec.INT.optionalFieldOf("layers", 1).forGetter(MarkEntry::layers)
    ).apply(inst, MarkEntry::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, MarkEntry> STREAM_CODEC =
            ByteBufCodecs.fromCodecWithRegistries(CODEC);

    public MarkEntry {
        layers = Math.max(1, Math.min(layers, MAX_LAYERS));
    }

    public MarkEntry withLayers(int newLayers) {
        return new MarkEntry(id, newLayers);
    }
}
