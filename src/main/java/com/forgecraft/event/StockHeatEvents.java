package com.forgecraft.event;

import com.forgecraft.forging.ForgeMaterial;
import com.forgecraft.forging.ForgePartData;
import com.forgecraft.forging.HeatState;
import com.forgecraft.forging.StockHeat;
import com.forgecraft.registry.ModComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * 料的温度在界面上的两处：悬停词，与凉透之后的收尾。
 *
 * <p>料是原版物品，不能像 {@code ForgePartItem} 那样覆写 {@code appendHoverText}，
 * 所以悬停走 {@link ItemTooltipEvent}。冷却本身不 tick，读的时候按世界时间折算；
 * 这里只负责把凉回常温的组件摘掉，让料重新和冷锭叠。
 */
public final class StockHeatEvents {
    private StockHeatEvents() {
    }

    /** 悬停：一行火候词；F3+H 再补温度与两条带。 */
    public static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        StockHeat heat = StockHeat.of(stack);
        ForgeMaterial material = StockHeat.materialOf(stack);
        if (heat == null || material == null) {
            return;
        }

        Player player = event.getEntity();
        long now = player == null ? heat.measuredAt() : player.level().getGameTime();
        float temperature = heat.temperatureAt(now, material);
        if (temperature <= ForgePartData.AMBIENT + 0.01F) {
            return;
        }

        HeatState state = StockHeat.stateOf(stack, now);
        event.getToolTip().add(state.displayName().copy().withStyle(state.color()));

        TooltipFlag flag = event.getFlags();
        if (flag.isAdvanced()) {
            event.getToolTip().add(Component.translatable("tooltip.forgecraft.stock.bands",
                            material.forgeLow(), material.forgeHigh(),
                            material.quenchLow(), material.quenchHigh())
                    .withStyle(ChatFormatting.DARK_GRAY));
            event.getToolTip().add(Component.translatable("tooltip.forgecraft.stock.temperature",
                            Math.round(temperature))
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    /** 每秒扫一次背包：凉透的料摘掉组件，冷锭才能重新叠成一摞。 */
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || player.tickCount % 20 != 0) {
            return;
        }
        long now = player.level().getGameTime();
        Inventory inventory = player.getInventory();
        boolean changed = false;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!stack.has(ModComponents.STOCK_HEAT.get()) || !StockHeat.isCold(stack, now)) {
                continue;
            }
            stack.remove(ModComponents.STOCK_HEAT.get());
            changed = true;
        }
        if (changed) {
            inventory.setChanged();
        }
    }
}
