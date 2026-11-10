package com.forgecraft.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import com.forgecraft.core.BladeCoreData;
import com.forgecraft.core.ForgeData;
import com.forgecraft.core.ForgeDataUtils;
import com.forgecraft.registry.ModComponents;

/**
 * The memory core left behind by a shattered weapon. Holds a complete snapshot
 * of the weapon, usable for a normal reforge or a perfect reversal.
 */
public class BladeCoreItem extends Item {
    public BladeCoreItem(Properties properties) {
        super(properties);
    }

    public static BladeCoreData coreData(ItemStack stack) {
        return stack.get(ModComponents.BLADE_CORE.get());
    }

    @Override
    public Component getName(ItemStack stack) {
        BladeCoreData core = coreData(stack);
        if (core == null) {
            return super.getName(stack);
        }
        return Component.translatable("item.forgecraft.blade_core.named", core.weaponName());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        BladeCoreData core = coreData(stack);
        if (core == null) {
            tooltip.add(Component.translatable("tooltip.forgecraft.blade_core.empty").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        ForgeData data = ForgeDataUtils.getOrEmpty(core.weapon());
        tooltip.add(Component.translatable("tooltip.forgecraft.blade_core.peak", data.lineagePeak()).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.forgecraft.blade_core.memory", core.memory(), BladeCoreData.MAX_MEMORY)
                .withStyle(core.isExhausted() ? ChatFormatting.DARK_RED : ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.forgecraft.blade_core.rebirths", data.rebirths()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.forgecraft.blade_core.cause", Component.translatable("shatter_cause.forgecraft." + core.cause().getSerializedName()))
                .withStyle(ChatFormatting.DARK_RED));
        if (data.cracks() > 0) {
            tooltip.add(Component.translatable("tooltip.forgecraft.cracks", data.cracks(), ForgeData.MAX_CRACKS).withStyle(ChatFormatting.RED));
        }
        if (core.isExhausted()) {
            tooltip.add(Component.translatable("tooltip.forgecraft.blade_core.exhausted").withStyle(ChatFormatting.DARK_RED));
        }
        if (core.isEnchanted()) {
            tooltip.add(Component.translatable("tooltip.forgecraft.blade_core.enchanted").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        if (flag.isAdvanced()) {
            tooltip.add(Component.translatable("tooltip.forgecraft.blade_core.hint_reforge").withStyle(ChatFormatting.DARK_GRAY));
            tooltip.add(Component.translatable("tooltip.forgecraft.blade_core.hint_restore").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        BladeCoreData core = coreData(stack);
        return core != null && ForgeDataUtils.getOrEmpty(core.weapon()).rank() >= 7;
    }
}
