package com.forgecraft.event;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEnchantItemEvent;
import com.forgecraft.ForgeCraft;
import com.forgecraft.core.ForgeDataUtils;

/**
 * M4: forged weapons reject Mending. Everything else is allowed; to keep
 * forging, the weapon has to be de-enchanted first (see the anvil action).
 */
@EventBusSubscriber(modid = ForgeCraft.MOD_ID)
public final class ForgeEnchantEvents {
    private ForgeEnchantEvents() {
    }

    @SubscribeEvent
    static void onEnchant(PlayerEnchantItemEvent event) {
        ItemStack stack = event.getEnchantedItem();
        if (!ForgeDataUtils.isForged(stack)) {
            return;
        }
        event.getEnchantments().removeIf(instance -> instance.enchantment.is(Enchantments.MENDING));
        Holder<Enchantment> mending = event.getEntity().level().registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.MENDING);
        EnchantmentHelper.updateEnchantments(stack, mutable -> mutable.set(mending, 0));
        event.getEntity().displayClientMessage(Component.translatable("message.forgecraft.mending_ban")
                .withStyle(ChatFormatting.DARK_RED), true);
    }

    @SubscribeEvent
    static void onAnvilUpdate(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();
        if (!ForgeDataUtils.isForged(left) || right.isEmpty() || !right.is(Items.ENCHANTED_BOOK)) {
            return;
        }
        Holder<Enchantment> mending = event.getPlayer().level().registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.MENDING);
        if (EnchantmentHelper.getEnchantmentsForCrafting(right).getLevel(mending) > 0) {
            event.setCanceled(true);
            event.getPlayer().displayClientMessage(Component.translatable("message.forgecraft.mending_ban")
                    .withStyle(ChatFormatting.DARK_RED), true);
        }
    }
}
