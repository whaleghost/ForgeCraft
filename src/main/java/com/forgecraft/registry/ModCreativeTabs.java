package com.forgecraft.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import com.forgecraft.ForgeCraft;

public final class ModCreativeTabs {
    private ModCreativeTabs() {
    }

    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ForgeCraft.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> FORGECRAFT = TABS.register("forgecraft",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.forgecraft"))
                    .icon(() -> new ItemStack(ModItems.FORGING_HAMMER.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.FORGING_HAMMER.get());
                        output.accept(ModItems.STEEL_INGOT.get());
                        output.accept(ModItems.DEEPSTONE_STEEL_INGOT.get());
                        output.accept(ModItems.EMBER_DUST.get());
                        output.accept(ModItems.PURE_EMBER_DUST.get());
                        output.accept(ModItems.QUENCH_OIL.get());
                        output.accept(ModItems.BLOOD_QUENCH_VIAL.get());
                        output.accept(ModItems.DRAGONFLAME_ESSENCE.get());
                        output.accept(ModItems.STARFIRE_CRYSTAL.get());
                        output.accept(ModItems.SCRAP_IRON.get());
                        output.accept(ModItems.CLOCKWORK_OF_REGRET.get());
                        output.accept(ModItems.EMBERBLADE.get());
                        output.accept(ModItems.GRAVEKEEPER.get());
                        output.accept(ModItems.INQUISITOR.get());
                        output.accept(ModItems.SILVER_NEEDLE.get());
                        for (String id : new String[]{"crude_forge_anvil", "steel_forge_anvil", "dwarf_forge_anvil",
                                "meteoric_forge_anvil", "dragonflame_forge_anvil", "forge_hearth", "bellows",
                                "quench_barrel"}) {
                            net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(
                                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(ForgeCraft.MOD_ID, id))
                                    .ifPresent(block -> output.accept(block));
                        }
                    })
                    .build());

    public static void register(net.neoforged.bus.api.IEventBus bus) {
        TABS.register(bus);
    }
}