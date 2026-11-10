package com.forgecraft.core;

import com.google.gson.JsonElement;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import com.forgecraft.ForgeCraft;

/**
 * Lookup of material profiles by item. Filled by the datapack reload listener,
 * with sane defaults when no data is available (e.g. on a remote client).
 */
public final class MaterialRegistry {
    private MaterialRegistry() {
    }

    public static final MaterialProfile DEFAULT = new MaterialProfile(2, 3, 40, 80, 1.0D);

    private static volatile Map<Item, MaterialProfile> profiles = Map.of();

    public static MaterialProfile get(ItemStack stack) {
        return get(stack.getItem());
    }

    public static MaterialProfile get(Item item) {
        return profiles.getOrDefault(item, DEFAULT);
    }

    public static void apply(Map<ResourceLocation, JsonElement> raw) {
        Map<Item, MaterialProfile> built = new HashMap<>();
        raw.forEach((id, json) -> MaterialProfile.ENTRY_CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, json)
                .resultOrPartial(error -> ForgeCraft.LOGGER.error("Invalid material profile {}: {}", id, error))
                .ifPresent(entry -> {
                    for (ResourceLocation itemId : entry.items()) {
                        BuiltInRegistries.ITEM.getOptional(itemId).ifPresent(item -> built.put(item, entry.profile()));
                    }
                }));
        profiles = Map.copyOf(built);
        ForgeCraft.LOGGER.info("Loaded {} forge material profiles", built.size());
    }

    public static void clear() {
        profiles = Map.of();
    }
}
