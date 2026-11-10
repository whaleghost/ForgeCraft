package com.forgecraft.registry;

import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import com.forgecraft.ForgeCraft;
import com.forgecraft.item.BladeCoreItem;
import com.forgecraft.item.SignatureAxeItem;
import com.forgecraft.item.SignatureKind;
import com.forgecraft.item.SignatureMaceItem;
import com.forgecraft.item.SignatureSwordItem;

public final class ModItems {
    private ModItems() {
    }

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ForgeCraft.MOD_ID);

    // ------------------------------------------------------------------
    // Materials
    // ------------------------------------------------------------------
    public static final DeferredItem<Item> STEEL_INGOT = ITEMS.registerSimpleItem("steel_ingot");
    public static final DeferredItem<Item> DEEPSTONE_STEEL_INGOT = ITEMS.registerSimpleItem("deepstone_steel_ingot");
    public static final DeferredItem<Item> EMBER_DUST = ITEMS.registerSimpleItem("ember_dust");
    public static final DeferredItem<Item> PURE_EMBER_DUST = ITEMS.registerSimpleItem("pure_ember_dust");
    public static final DeferredItem<Item> QUENCH_OIL = ITEMS.registerSimpleItem("quench_oil");
    public static final DeferredItem<Item> BLOOD_QUENCH_VIAL = ITEMS.registerSimpleItem("blood_quench_vial",
            new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> DRAGONFLAME_ESSENCE = ITEMS.registerSimpleItem("dragonflame_essence",
            new Item.Properties().rarity(Rarity.RARE).fireResistant());
    public static final DeferredItem<Item> STARFIRE_CRYSTAL = ITEMS.registerSimpleItem("starfire_crystal",
            new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredItem<Item> SCRAP_IRON = ITEMS.registerSimpleItem("scrap_iron");

    // ------------------------------------------------------------------
    // Tools and memory items
    // ------------------------------------------------------------------
    public static final DeferredItem<Item> FORGING_HAMMER = ITEMS.registerItem("forging_hammer",
            properties -> new Item(properties.durability(250)),
            new Item.Properties().stacksTo(1));

    public static final DeferredItem<BladeCoreItem> BLADE_CORE = ITEMS.registerItem("blade_core",
            BladeCoreItem::new,
            new Item.Properties().stacksTo(1).rarity(Rarity.RARE).fireResistant());

    public static final DeferredItem<Item> CLOCKWORK_OF_REGRET = ITEMS.registerItem("clockwork_of_regret",
            Item::new,
            new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());


    // ------------------------------------------------------------------
    // Signature weapons (design 9.4) - side grades with innate marks
    // ------------------------------------------------------------------
    public static final DeferredItem<SignatureSwordItem> EMBERBLADE = ITEMS.registerItem("emberblade",
            properties -> new SignatureSwordItem(ModTiers.STEEL,
                    properties.attributes(SwordItem.createAttributes(ModTiers.STEEL, 2, -2.4F)),
                    SignatureKind.EMBERBLADE),
            new Item.Properties().rarity(Rarity.UNCOMMON));

    public static final DeferredItem<SignatureAxeItem> GRAVEKEEPER = ITEMS.registerItem("gravekeeper",
            properties -> new SignatureAxeItem(ModTiers.STEEL,
                    properties.attributes(AxeItem.createAttributes(ModTiers.STEEL, 4.0F, -3.4F)),
                    SignatureKind.GRAVEKEEPER),
            new Item.Properties().rarity(Rarity.UNCOMMON));

    public static final DeferredItem<SignatureMaceItem> INQUISITOR = ITEMS.registerItem("inquisitor",
            properties -> new SignatureMaceItem(
                    properties.attributes(MaceItem.createAttributes()),
                    SignatureKind.INQUISITOR),
            new Item.Properties().rarity(Rarity.UNCOMMON));

    public static final DeferredItem<SignatureSwordItem> SILVER_NEEDLE = ITEMS.registerItem("silver_needle",
            properties -> new SignatureSwordItem(ModTiers.STEEL,
                    properties.attributes(SwordItem.createAttributes(ModTiers.STEEL, 0, -1.8F)),
                    SignatureKind.SILVER_NEEDLE),
            new Item.Properties().rarity(Rarity.UNCOMMON));

    public static void register(net.neoforged.bus.api.IEventBus bus) {
        ITEMS.register(bus);
    }
}
