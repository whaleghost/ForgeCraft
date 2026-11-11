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
 * Forge fuels. A fuel is consumed when a forging session starts and determines
 * the highest heat the forge can reach.
 */
public final class FuelRegistry {
    private FuelRegistry() {
    }

    public record FuelProfile(int maxHeat, int heatGain, int burnTicks) {
        public static final MapCodec<FuelProfile> MAP_CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
                Codec.INT.optionalFieldOf("max_heat", 80).forGetter(FuelProfile::maxHeat),
                Codec.INT.optionalFieldOf("heat_gain", 15).forGetter(FuelProfile::heatGain),
                Codec.INT.optionalFieldOf("burn_ticks", 2400).forGetter(FuelProfile::burnTicks)
        ).apply(inst, FuelProfile::new));

        public static final Codec<FuelProfile> CODEC = MAP_CODEC.codec();
    }

    private record Entry(ResourceLocation item, FuelProfile profile) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                ResourceLocation.CODEC.fieldOf("item").forGetter(Entry::item),
                FuelProfile.MAP_CODEC.forGetter(Entry::profile)
        ).apply(inst, Entry::new));
    }

    private static final Codec<List<Entry>> FILE_CODEC = Entry.CODEC.listOf().fieldOf("fuels").codec();

    public static final FuelProfile DEFAULT = new FuelProfile(80, 15, 2400);

    private static volatile Map<Item, FuelProfile> fuels = Map.of();

    public static FuelProfile get(ItemStack stack) {
        if (stack.isEmpty()) {
            return DEFAULT;
        }
        return fuels.getOrDefault(stack.getItem(), DEFAULT);
    }

    public static boolean isFuel(ItemStack stack) {
        return !stack.isEmpty() && (fuels.containsKey(stack.getItem()) || stack.is(com.forgecraft.registry.ModTags.FORGE_FUELS));
    }

    public static void apply(JsonElement json) {
        FILE_CODEC.parse(JsonOps.INSTANCE, json)
                .resultOrPartial(error -> ForgeCraft.LOGGER.error("Invalid fuel data: {}", error))
                .ifPresent(entries -> {
                    Map<Item, FuelProfile> built = new HashMap<>();
                    for (Entry entry : entries) {
                        BuiltInRegistries.ITEM.getOptional(entry.item())
                                .ifPresent(item -> built.put(item, entry.profile()));
                    }
                    fuels = Map.copyOf(built);
                });
    }

    public static void clear() {
        fuels = Map.of();
        }
}