package com.forgecraft.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/**
 * Innate effects of the four signature weapons (design 9.4). They are all side
 * grades: each one trades raw numbers for a conditional effect.
 */
public enum SignatureKind {
    EMBERBLADE("emberblade", "tooltip.forgecraft.innate.emberblade", ChatFormatting.GOLD),
    GRAVEKEEPER("gravekeeper", "tooltip.forgecraft.innate.gravekeeper", ChatFormatting.DARK_RED),
    INQUISITOR("inquisitor", "tooltip.forgecraft.innate.inquisitor", ChatFormatting.AQUA),
    SILVER_NEEDLE("silver_needle", "tooltip.forgecraft.innate.silver_needle", ChatFormatting.WHITE);

    private final String key;
    private final String translationKey;
    private final ChatFormatting color;

    SignatureKind(String key, String translationKey, ChatFormatting color) {
        this.key = key;
        this.translationKey = translationKey;
        this.color = color;
    }

    public String key() {
        return this.key;
    }

    public Component description() {
        return Component.translatable(this.translationKey).withStyle(this.color);
    }
}
