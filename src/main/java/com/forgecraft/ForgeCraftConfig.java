package com.forgecraft;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Common config. Everything that shapes the risk curve lives here so packs and
 * servers can tune without touching code.
 */
public final class ForgeCraftConfig {
    private ForgeCraftConfig() {
    }

    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.BooleanValue HARDCORE_MODE;
    public static final ModConfigSpec.BooleanValue SIMPLIFIED_FORGE;
    public static final ModConfigSpec.IntValue PERFECT_WINDOW;
    public static final ModConfigSpec.IntValue GOOD_WINDOW;
    public static final ModConfigSpec.IntValue HEAT_DECAY_INTERVAL;
    public static final ModConfigSpec.IntValue STRIKE_COOLDOWN;
    public static final ModConfigSpec.BooleanValue BLADE_CORES_FOR_BELOW_FOUR;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.push("forging");
        PERFECT_WINDOW = builder
                .comment("Half width of the perfect strike zone, in marker units (0-100).")
                .defineInRange("perfect_window", 5, 1, 30);
        GOOD_WINDOW = builder
                .comment("Half width of the good strike zone, in marker units (0-100).")
                .defineInRange("good_window", 15, 2, 45);
        HEAT_DECAY_INTERVAL = builder
                .comment("Ticks between natural heat loss while forging.")
                .defineInRange("heat_decay_interval", 10, 1, 200);
        STRIKE_COOLDOWN = builder
                .comment("Minimum ticks between two strikes.")
                .defineInRange("strike_cooldown", 8, 1, 40);
        SIMPLIFIED_FORGE = builder
                .comment("Accessibility mode: strikes are judged automatically (lower quality).")
                .define("simplified_forge", false);
        builder.pop();

        builder.push("risk");
        HARDCORE_MODE = builder
                .comment("Hardcore: shattered weapons never leave a blade core behind.")
                .define("hardcore_mode", false);
        BLADE_CORES_FOR_BELOW_FOUR = builder
                .comment("Also drop blade cores for weapons below +4 (design default is false).")
                .define("cores_below_rank_four", false);
        builder.pop();

        SPEC = builder.build();
    }
}
