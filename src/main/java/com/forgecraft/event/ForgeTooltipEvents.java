package com.forgecraft.event;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringUtil;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import com.forgecraft.ForgeCraft;
import com.forgecraft.core.ForgeData;
import com.forgecraft.core.ForgeDataUtils;
import com.forgecraft.core.ForgeMark;
import com.forgecraft.core.MarkEntry;
import com.forgecraft.core.Scar;

/**
 * Adds the forge record (rank, marks, cracks, welds, scars, history) to item
 * tooltips.
 */
@EventBusSubscriber(modid = ForgeCraft.MOD_ID)
public final class ForgeTooltipEvents {
    private ForgeTooltipEvents() {
    }

    @SubscribeEvent
    static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        ForgeData data = ForgeDataUtils.get(stack);
        if (data == null) {
            return;
        }
        List<Component> tooltip = event.getToolTip();
        if (stack.getItem() instanceof com.forgecraft.item.SignatureSwordItem signature) {
            tooltip.add(signature.kind().description());
        } else if (stack.getItem() instanceof com.forgecraft.item.SignatureAxeItem signature) {
            tooltip.add(signature.kind().description());
        } else if (stack.getItem() instanceof com.forgecraft.item.SignatureMaceItem signature) {
            tooltip.add(signature.kind().description());
        }
        tooltip.add(Component.translatable("tooltip.forgecraft.rank", data.rank(), data.materialCap())
                .withStyle(ChatFormatting.GOLD));
        if (data.cracks() > 0) {
            tooltip.add(Component.translatable("tooltip.forgecraft.cracks", data.cracks(), ForgeData.MAX_CRACKS)
                    .withStyle(ChatFormatting.RED));
        }
        tooltip.add(Component.translatable("tooltip.forgecraft.welds", data.weldCount(), ForgeData.MAX_WELDS)
                .withStyle(ChatFormatting.DARK_GRAY));
        if (!data.marks().isEmpty()) {
            tooltip.add(Component.translatable("tooltip.forgecraft.marks").withStyle(ChatFormatting.DARK_AQUA));
            for (MarkEntry entry : data.marks()) {
                ForgeMark mark = ForgeMark.byId(entry.id());
                if (mark != null) {
                    tooltip.add(Component.literal(" §8• ")
                            .append(Component.translatable(mark.translationKey()).withStyle(ChatFormatting.AQUA))
                            .append(entry.layers() > 1 ? Component.literal(" " + entry.layers()).withStyle(ChatFormatting.GRAY) : Component.empty()));
                }
            }
        }
        if (!data.scars().isEmpty()) {
            tooltip.add(Component.translatable("tooltip.forgecraft.scars").withStyle(ChatFormatting.DARK_RED));
            for (net.minecraft.resources.ResourceLocation scar : data.scars()) {
                Component name = Component.literal(" §8• ").append(Component.literal(ForgeDataUtils.scarName(scar))
                        .withStyle(ChatFormatting.RED));
                tooltip.add(name);
                for (Scar value : Scar.values()) {
                    if (value.id().equals(scar)) {
                        tooltip.add(Component.literal("   ").append(Component.translatable(value.translationKey() + ".desc"))
                                .withStyle(ChatFormatting.DARK_GRAY));
                    }
                }
            }
        }
        if (data.rebirths() > 0 || data.lineagePeak() > data.rank()) {
            tooltip.add(Component.translatable("tooltip.forgecraft.lineage", data.lineagePeak(), data.rebirths())
                    .withStyle(ChatFormatting.DARK_PURPLE));
        }
        if (data.lockedProgress() > 0) {
            tooltip.add(Component.translatable("tooltip.forgecraft.locked_progress", data.lockedProgress())
                    .withStyle(ChatFormatting.GOLD));
        }
        if (!data.forgedBy().isEmpty()) {
            tooltip.add(Component.translatable("tooltip.forgecraft.forged_by", data.forgedBy())
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
        if (stack.getDamageValue() > 0) {
            tooltip.add(Component.translatable("tooltip.forgecraft.needs_full").withStyle(ChatFormatting.DARK_GRAY));
        }
        if (event.getFlags().isAdvanced()) {
            for (String line : data.history()) {
                tooltip.add(Component.literal("§8" + StringUtil.truncateStringIfNecessary(line, 60, true)));
            }
        }
    }
}