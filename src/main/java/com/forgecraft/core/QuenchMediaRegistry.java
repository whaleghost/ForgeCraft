package com.forgecraft.core;

import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import com.forgecraft.ForgeCraft;

/**
 * Quench media profiles (design 5.3). Loaded from
 * {@code data/forgecraft/forgecraft/quench_media.json}.
 */
public final class QuenchMediaRegistry {
    private QuenchMediaRegistry() {
    }

    public record QuenchProfile(double success, int quality, double crack, double shatter, double rareMark) {
        public static final MapCodec<QuenchProfile> MAP_CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
                Codec.DOUBLE.optionalFieldOf("success", 0.0D).forGetter(QuenchProfile::success),
                Codec.INT.optionalFieldOf("quality", 0).forGetter(QuenchProfile::quality),
                Codec.DOUBLE.optionalFieldOf("crack", 0.0D).forGetter(QuenchProfile::crack),
                Codec.DOUBLE.optionalFieldOf("shatter", 0.0D).forGetter(QuenchProfile::shatter),
                Codec.DOUBLE.optionalFieldOf("rare_mark", 0.0D).forGetter(QuenchProfile::rareMark)
        ).apply(inst, QuenchProfile::new));

        public static final Codec<QuenchProfile> CODEC = MAP_CODEC.codec();
    }

    private record Entry(ResourceLocation item, QuenchProfile profile) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                ResourceLocation.CODEC.fieldOf("item").forGetter(Entry::item),
                QuenchProfile.MAP_CODEC.forGetter(Entry::profile)
        ).apply(inst, Entry::new));
    }

    private static final Codec<List<Entry>> FILE_CODEC = Entry.CODEC.listOf().fieldOf("media").codec();

    public static final QuenchProfile WATER = new QuenchProfile(0.0D, 0, 0.0D, 0.0D, 0.0D);
    public static final String WATER_NAME = "水";

    private static volatile Map<Item, QuenchProfile> media = Map.of();

    public static QuenchProfile get(ItemStack stack) {
        if (stack.isEmpty()) {
            return WATER;
        }
        return media.getOrDefault(stack.getItem(), WATER);
    }

    public static void apply(JsonElement json) {
        FILE_CODEC.parse(JsonOps.INSTANCE, json)
                .resultOrPartial(error -> ForgeCraft.LOGGER.error("Invalid quench media data: {}", error))
                .ifPresent(entries -> {
                    Map<Item, QuenchProfile> built = new HashMap<>();
                    for (Entry entry : entries) {
                        BuiltInRegistries.ITEM.getOptional(entry.item())
                                .ifPresent(item -> built.put(item, entry.profile()));
                    }
                    media = Map.copyOf(built);
                });
    }

    public static void clear() {
        media = Map.of();
    }
}
