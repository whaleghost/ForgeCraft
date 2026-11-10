package com.forgecraft.core;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/**
 * Why a weapon shattered. Drives the scar inherited by the next reforge.
 */
public enum ShatterCause implements StringRepresentable {
    OVERHEAT,
    CRACK,
    QUENCH,
    COMBAT,
    LOST;

    @Override
    public String getSerializedName() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public static ShatterCause byName(String name) {
        for (ShatterCause cause : values()) {
            if (cause.getSerializedName().equals(name)) {
                return cause;
            }
        }
        return COMBAT;
    }
}
