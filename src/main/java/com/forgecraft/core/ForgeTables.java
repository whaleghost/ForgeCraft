package com.forgecraft.core;

import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.forgecraft.ForgeCraft;

/**
 * Success / crack / downgrade / shatter odds per target rank (design 6.2).
 */
public final class ForgeTables {
    private ForgeTables() {
    }

    public record RankOdds(int target, double success, double crack, double downgrade, double shatter) {
        public static final Codec<RankOdds> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                Codec.INT.fieldOf("target").forGetter(RankOdds::target),
                Codec.DOUBLE.fieldOf("success").forGetter(RankOdds::success),
                Codec.DOUBLE.optionalFieldOf("crack", 0.0D).forGetter(RankOdds::crack),
                Codec.DOUBLE.optionalFieldOf("downgrade", 0.0D).forGetter(RankOdds::downgrade),
                Codec.DOUBLE.optionalFieldOf("shatter", 0.0D).forGetter(RankOdds::shatter)
        ).apply(inst, RankOdds::new));
    }

    private static final Codec<List<RankOdds>> FILE_CODEC = RankOdds.CODEC.listOf().fieldOf("ranks").codec();

    private static Map<Integer, RankOdds> odds = defaults();

    public static RankOdds forTarget(int target) {
        return odds.getOrDefault(target, odds.getOrDefault(ForgeData.MAX_RANK, defaultOdds()));
    }

    public static void apply(JsonElement json) {
        FILE_CODEC.parse(JsonOps.INSTANCE, json)
                .resultOrPartial(error -> ForgeCraft.LOGGER.error("Invalid forge success table: {}", error))
                .ifPresent(list -> {
                    Map<Integer, RankOdds> built = new HashMap<>();
                    for (RankOdds entry : list) {
                        built.put(entry.target(), entry);
                    }
                    if (!built.isEmpty()) {
                        odds = Map.copyOf(built);
                    }
                });
    }

    public static void reset() {
        odds = defaults();
    }

    private static RankOdds defaultOdds() {
        return new RankOdds(10, 15.0D, 34.0D, 26.0D, 25.0D);
    }

    private static Map<Integer, RankOdds> defaults() {
        Map<Integer, RankOdds> map = new HashMap<>();
        map.put(1, new RankOdds(1, 100.0D, 0.0D, 0.0D, 0.0D));
        map.put(2, new RankOdds(2, 90.0D, 8.0D, 2.0D, 0.0D));
        map.put(3, new RankOdds(3, 80.0D, 12.0D, 6.0D, 0.0D));
        map.put(4, new RankOdds(4, 75.0D, 15.0D, 8.0D, 2.0D));
        map.put(5, new RankOdds(5, 65.0D, 20.0D, 11.0D, 4.0D));
        map.put(6, new RankOdds(6, 55.0D, 24.0D, 14.0D, 7.0D));
        map.put(7, new RankOdds(7, 45.0D, 27.0D, 17.0D, 11.0D));
        map.put(8, new RankOdds(8, 35.0D, 30.0D, 20.0D, 15.0D));
        map.put(9, new RankOdds(9, 25.0D, 32.0D, 23.0D, 20.0D));
        map.put(10, new RankOdds(10, 15.0D, 34.0D, 26.0D, 25.0D));
        return Map.copyOf(map);
    }
}
