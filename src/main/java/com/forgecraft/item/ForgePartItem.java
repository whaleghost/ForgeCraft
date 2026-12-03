package com.forgecraft.item;

import com.forgecraft.forging.ForgePartData;
import com.forgecraft.forging.ForgeType;
import com.forgecraft.forging.HeatState;
import com.forgecraft.registry.ModComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * 件：定了形、还没成器的半成品，七个件型各一件物品（剑刃、斧刃、镐头……）。
 *
 * <p>件型是物品的身份；料、温度、回炉次数、件态、成色、缺陷与种子都在
 * {@link ModComponents#FORGE_PART} 组件里（见 docs/锻打与强化.md §3.0）。
 * 物品名只由料与件型拼成，例如“铁剑刃”；之后不论淬没淬、裂没裂，名字都不再变。
 *
 * <p>悬停第一行是件态，第二行是火候词；成色淬火后才写数字。
 * 按 F3+H 的详细模式补温度带与当前温度，方便实测。
 */
public class ForgePartItem extends Item {
    private final ForgeType type;

    public ForgePartItem(ForgeType type, Properties properties) {
        super(properties);
        this.type = type;
    }

    public ForgeType type() {
        return type;
    }

    /** 栈上的件数据；没有组件的老档按一件干净的铁件算。 */
    public static ForgePartData dataOf(ItemStack stack) {
        ForgePartData data = stack.get(ModComponents.FORGE_PART.get());
        return data == null ? ForgePartData.blank() : data;
    }

    /** 名字随料变，不随件态变：铁剑刃打完、淬完、裂了，都还叫铁剑刃。 */
    @Override
    public Component getName(ItemStack stack) {
        ForgePartData data = dataOf(stack);
        return Component.translatable("item.forgecraft.forged_part",
                data.material().displayName(), type.displayName());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context,
                                List<Component> tooltip, TooltipFlag flag) {
        ForgePartData data = dataOf(stack);
        HeatState heat = data.heatState();

        // 第一行件态，第二行火候词；新手看词，老手看颜色。
        tooltip.add(data.state().displayName().copy().withStyle(data.state().color()));
        tooltip.add(heat.displayName().copy().withStyle(heat.color()));

        if (data.reforgeCount() > 0) {
            tooltip.add(Component.translatable("tooltip.forgecraft.part.reforge", data.reforgeCount())
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
        if (data.qualityRevealed()) {
            tooltip.add(Component.translatable("tooltip.forgecraft.part.quality", data.quality())
                    .withStyle(ChatFormatting.GOLD));
        }

        // 过烧既是火候也是既成事实：正热着的时候火候那行已经写了，不重复。
        if (data.defects().quenchFailed()) {
            tooltip.add(Component.translatable("tooltip.forgecraft.part.quench_failed")
                    .withStyle(ChatFormatting.RED));
        }
        if (data.defects().untempered()) {
            tooltip.add(Component.translatable("tooltip.forgecraft.part.untempered")
                    .withStyle(ChatFormatting.RED));
        }
        if (data.defects().burnt() && heat != HeatState.BURNT) {
            tooltip.add(Component.translatable("tooltip.forgecraft.part.burnt")
                    .withStyle(ChatFormatting.WHITE));
        }

        if (flag.isAdvanced()) {
            tooltip.add(Component.translatable("tooltip.forgecraft.part.bands",
                            data.material().forgeLow(), data.material().forgeHigh(),
                            data.material().quenchLow(), data.material().quenchHigh())
                    .withStyle(ChatFormatting.DARK_GRAY));
            tooltip.add(Component.translatable("tooltip.forgecraft.part.temperature", data.temperature())
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
