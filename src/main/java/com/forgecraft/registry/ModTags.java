package com.forgecraft.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import com.forgecraft.ForgeCraft;

public final class ModTags {
    private ModTags() {
    }

    public static final TagKey<Item> FORGEABLE_WEAPONS = item("forgeable_weapons");
    public static final TagKey<Item> FORGE_FUELS = item("forge_fuels");
    public static final TagKey<Item> QUENCH_MEDIA = item("quench_media");
    public static final TagKey<Item> CATALYSTS = item("catalysts");
    public static final TagKey<Item> FORGE_MATERIALS = item("forge_materials");
    public static final TagKey<Item> REPAIR_MATERIALS = item("repair_materials");
    public static final TagKey<Item> MEMORY_MEDIA = item("memory_media");
    public static final TagKey<Item> HIGH_PURITY_EMBER_DUST = item("high_purity_ember_dust");
    public static final TagKey<Item> SIGNATURE_WEAPONS = item("signature_weapons");

    private static TagKey<Item> item(String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(ForgeCraft.MOD_ID, path));
    }
}
