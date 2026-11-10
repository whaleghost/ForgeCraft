package com.forgecraft.data;

import com.google.gson.JsonElement;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import com.google.gson.Gson;
import net.minecraft.util.profiling.ProfilerFiller;
import com.forgecraft.ForgeCraft;
import com.forgecraft.core.ForgeTables;
import com.forgecraft.core.FuelRegistry;
import com.forgecraft.core.MarkPools;
import com.forgecraft.core.QuenchMediaRegistry;

/**
 * Loads the rule tables that live directly under {@code data/forgecraft/forgecraft/}.
 */
public final class ForgeRulesReloadListener extends SimpleJsonResourceReloadListener {
    public static final ForgeRulesReloadListener INSTANCE = new ForgeRulesReloadListener();

    private ForgeRulesReloadListener() {
        super(new Gson(), "forgecraft/rules");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> objects, ResourceManager resourceManager, ProfilerFiller profiler) {
        ForgeTables.reset();
        MarkPools.reset();
        int[] applied = {0};
        objects.forEach((id, json) -> {
            switch (id.getPath()) {
                case "success_table" -> {
                    ForgeTables.apply(json);
                    applied[0]++;
                }
                case "quench_media" -> {
                    QuenchMediaRegistry.apply(json);
                    applied[0]++;
                }
                case "fuels" -> {
                    FuelRegistry.apply(json);
                    applied[0]++;
                }
                case "mark_pools" -> {
                    MarkPools.apply(json);
                    applied[0]++;
                }
                default -> ForgeCraft.LOGGER.debug("Ignoring unknown forge rule file {}", id);
            }
        });
        ForgeCraft.LOGGER.info("Loaded {} ForgeCraft rule files", applied[0]);
    }
}
