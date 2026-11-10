package com.forgecraft.core;

import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import com.forgecraft.ForgeCraft;

/**
 * Data driven mark pools: which marks can be offered when a weapon reaches a rank.
 */
public final class MarkPools {
    private MarkPools() {
    }

    private record Entry(int rank, List<ResourceLocation> pool) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                Codec.INT.fieldOf("rank").forGetter(Entry::rank),
                ResourceLocation.CODEC.listOf().fieldOf("pool").forGetter(Entry::pool)
        ).apply(inst, Entry::new));
    }

    private static final Codec<List<Entry>> FILE_CODEC = Entry.CODEC.listOf().fieldOf("pools").codec();

    private static Map<Integer, List<ForgeMark>> pools = defaults();

    public static List<ForgeMark> poolFor(int rank) {
        int bestKey = -1;
        List<ForgeMark> best = List.of();
        for (Map.Entry<Integer, List<ForgeMark>> entry : pools.entrySet()) {
            if (entry.getKey() <= rank && entry.getKey() > bestKey) {
                bestKey = entry.getKey();
                best = entry.getValue();
            }
        }
        return best.isEmpty() ? ForgeMark.poolForRank(rank) : best;
    }

    public static void apply(JsonElement json) {
        FILE_CODEC.parse(JsonOps.INSTANCE, json)
                .resultOrPartial(error -> ForgeCraft.LOGGER.error("Invalid mark pool data: {}", error))
                .ifPresent(entries -> {
                    Map<Integer, List<ForgeMark>> built = new HashMap<>();
                    for (Entry entry : entries) {
                        List<ForgeMark> marks = new ArrayList<>();
                        for (ResourceLocation id : entry.pool()) {
                            ForgeMark mark = ForgeMark.byId(id);
                            if (mark != null) {
                                marks.add(mark);
                            }
                        }
                        if (!marks.isEmpty()) {
                            built.put(entry.rank(), List.copyOf(marks));
                        }
                    }
                    if (!built.isEmpty()) {
                        pools = Map.copyOf(built);
                    }
                });
    }

    public static void reset() {
        pools = defaults();
    }

    private static Map<Integer, List<ForgeMark>> defaults() {
        Map<Integer, List<ForgeMark>> map = new HashMap<>();
        map.put(3, List.of(ForgeMark.SHARPNESS, ForgeMark.ARMOR_BREACH, ForgeMark.TENACITY, ForgeMark.SWIFTNESS));
        map.put(6, List.of(ForgeMark.SHARPNESS, ForgeMark.ARMOR_BREACH, ForgeMark.TENACITY, ForgeMark.SWIFTNESS,
                ForgeMark.EMBER, ForgeMark.HUNT, ForgeMark.WARD));
        map.put(8, List.of(ForgeMark.SHARPNESS, ForgeMark.ARMOR_BREACH, ForgeMark.TENACITY, ForgeMark.SWIFTNESS,
                ForgeMark.EMBER, ForgeMark.HUNT, ForgeMark.WARD, ForgeMark.TEMPER));
        map.put(10, List.of(ForgeMark.MASTER_EDGE, ForgeMark.MASTER_GUARD));
        return Map.copyOf(map);
    }
}
