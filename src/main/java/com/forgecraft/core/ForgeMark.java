package com.forgecraft.core;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import com.forgecraft.ForgeCraft;

/**
 * Mark definitions. The pool a player can choose from is data driven (see
 * {@code data/forgecraft/forgecraft/mark_pools.json}); this enum carries the
 * behaviour that each mark id maps to.
 */
public enum ForgeMark {
    SHARPNESS("sharpness", 3),
    ARMOR_BREACH("armor_breach", 3),
    TENACITY("tenacity", 3),
    SWIFTNESS("swiftness", 3),
    EMBER("ember", 6),
    HUNT("hunt", 6),
    WARD("ward", 6),
    TEMPER("temper", 8),
    MASTER_EDGE("master_edge", 10),
    MASTER_GUARD("master_guard", 10);

    private final String key;
    private final int minRank;
    private final ResourceLocation id;

    ForgeMark(String key, int minRank) {
        this.key = key;
        this.minRank = minRank;
        this.id = ResourceLocation.fromNamespaceAndPath(ForgeCraft.MOD_ID, key);
    }

    public String key() {
        return this.key;
    }

    public ResourceLocation id() {
        return this.id;
    }

    public int minRank() {
        return this.minRank;
    }

    public int maxLayers() {
        return MarkEntry.MAX_LAYERS;
    }

    public boolean isMaster() {
        return this.minRank >= ForgeData.MAX_RANK;
    }

    public String translationKey() {
        return "mark." + ForgeCraft.MOD_ID + "." + this.key;
    }

    public String descriptionKey() {
        return this.translationKey() + ".desc";
    }

    @Nullable
    public static ForgeMark byId(ResourceLocation id) {
        if (!ForgeCraft.MOD_ID.equals(id.getNamespace())) {
            return null;
        }
        for (ForgeMark mark : values()) {
            if (mark.key.equals(id.getPath())) {
                return mark;
            }
        }
        return null;
    }

    public static List<ForgeMark> poolForRank(int rank) {
        List<ForgeMark> pool = new ArrayList<>();
        for (ForgeMark mark : values()) {
            if (mark.isMaster()) {
                if (rank >= ForgeData.MAX_RANK) {
                    pool.add(mark);
                }
                continue;
            }
            if (rank >= mark.minRank) {
                pool.add(mark);
            }
        }
        return pool;
    }
}
