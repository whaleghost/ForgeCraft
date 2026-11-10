package com.forgecraft.core;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/**
 * Anvil tiers. The effective forge cap is {@code min(tier.maxRank(), material cap)}.
 */
public enum ForgeAnvilTier implements StringRepresentable {
    CRUDE("crude", 3, "粗铁砧"),
    STEEL("steel", 5, "精钢砧"),
    DWARF("dwarf", 7, "矮人砧"),
    METEORIC("meteoric", 9, "陨铁砧"),
    DRAGONFLAME("dragonflame", 10, "龙焰砧");

    private final String key;
    private final int maxRank;
    private final String fallbackName;

    ForgeAnvilTier(String key, int maxRank, String fallbackName) {
        this.key = key;
        this.maxRank = maxRank;
        this.fallbackName = fallbackName;
    }

    public String key() {
        return this.key;
    }

    public int maxRank() {
        return this.maxRank;
    }

    public String blockId() {
        return this.key + "_forge_anvil";
    }

    public String translationKey() {
        return "anvil_tier." + "forgecraft." + this.key;
    }

    public String fallbackName() {
        return this.fallbackName;
    }

    public static ForgeAnvilTier byKey(String key) {
        for (ForgeAnvilTier tier : values()) {
            if (tier.key.equals(key.toLowerCase(Locale.ROOT))) {
                return tier;
            }
        }
        return CRUDE;
    }

    @Override
    public String getSerializedName() {
        return this.key;
    }
}
