package com.forgecraft.registry;

import com.forgecraft.ForgeCraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/**
 * 物品标签。
 *
 * <p>{@link #FORGE_STOCK} 是“料”：能放上砧、等着第一锤定型的原料。
 * 首版只收原版能当料用的几样（铁锭、金锭、钻石、下界合金锭）；
 * 模组的条形铁、板料与各料锭接进来时往标签里添，不改砧的代码。
 */
public final class ModItemTags {
    /** 料：铁锭、金锭、钻石、下界合金锭等。 */
    public static final TagKey<Item> FORGE_STOCK = create("forge_stock");

    private ModItemTags() {
    }

    private static TagKey<Item> create(String path) {
        return TagKey.create(Registries.ITEM,
                ResourceLocation.fromNamespaceAndPath(ForgeCraft.MODID, path));
    }
}
