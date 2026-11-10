package com.forgecraft.core;

import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import com.forgecraft.ForgeCraft;

/**
 * Permanent scars left behind by a shatter. Each scar is tied to a cause of death.
 */
public enum Scar {
    MELT("melt", ShatterCause.OVERHEAT),
    SOUL_REND("soul_rend", ShatterCause.CRACK),
    QUENCH_BURN("quench_burn", ShatterCause.QUENCH),
    VENDETTA("vendetta", ShatterCause.COMBAT);

    private final String key;
    private final ShatterCause cause;
    private final ResourceLocation id;

    Scar(String key, ShatterCause cause) {
        this.key = key;
        this.cause = cause;
        this.id = ResourceLocation.fromNamespaceAndPath(ForgeCraft.MOD_ID, key);
    }

    public String key() {
        return this.key;
    }

    public ResourceLocation id() {
        return this.id;
    }

    public ShatterCause cause() {
        return this.cause;
    }

    public String translationKey() {
        return "scar." + ForgeCraft.MOD_ID + "." + this.key;
    }

    @Nullable
    public static Scar forCause(ShatterCause cause) {
        for (Scar scar : values()) {
            if (scar.cause == cause) {
                return scar;
            }
        }
        return null;
    }
}
