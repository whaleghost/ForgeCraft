package com.forgecraft.data;

import com.google.gson.JsonElement;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import com.google.gson.Gson;
import net.minecraft.util.profiling.ProfilerFiller;
import com.forgecraft.core.MaterialRegistry;

public final class MaterialReloadListener extends SimpleJsonResourceReloadListener {
    public static final MaterialReloadListener INSTANCE = new MaterialReloadListener();

    private MaterialReloadListener() {
        super(new Gson(), "forgecraft/materials");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> objects, ResourceManager resourceManager, ProfilerFiller profiler) {
        MaterialRegistry.apply(objects);
    }
}
