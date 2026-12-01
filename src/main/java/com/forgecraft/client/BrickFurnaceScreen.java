package com.forgecraft.client;

import com.forgecraft.block.BrickFurnaceBlockEntity;
import com.forgecraft.menu.BrickFurnaceMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;

/**
 * 砖炉的炉门：左边一根火温尺，右边三块读数——炉温、燃料、状态；
 * 炉门右侧再接一页背包，方便把燃料拖进燃料格。
 *
 * <p>尺子是固定 0–1700，不随料换；煤的底温在尺上画一道金线，当前温度画到哪，
 * 一眼能看出离底温还有多远。燃料格可放可取，点火用打火石；燃料在点火时预付。
 */
public class BrickFurnaceScreen extends AbstractContainerScreen<BrickFurnaceMenu> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("forgecraft", "textures/gui/brick_furnace.png");
    private static final ResourceLocation BACKPACK_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("forgecraft", "textures/gui/brick_furnace_backpack.png");

    private static final int IMAGE_WIDTH = 352;
    private static final int IMAGE_HEIGHT = 150;
    private static final int PANEL_WIDTH = 176;

    /** 炉温尺的内框。 */
    private static final int GAUGE_X = 14;
    private static final int GAUGE_Y = 28;
    private static final int GAUGE_WIDTH = 18;
    private static final int GAUGE_HEIGHT = 84;

    /** 燃料条。 */
    private static final int BAR_X = 66;
    private static final int BAR_Y = 97;
    private static final int BAR_WIDTH = 96;
    private static final int BAR_HEIGHT = 5;

    private static final int LABEL_COLOR = 0xFF9A8B72;
    private static final int MUTED_COLOR = 0xFF8A7A64;
    private static final int PARCHMENT_COLOR = 0xFFE8D9B8;
    private static final int HINT_COLOR = 0xFF7E705C;

    public BrickFurnaceScreen(BrickFurnaceMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = IMAGE_WIDTH;
        this.imageHeight = IMAGE_HEIGHT;
        this.titleLabelX = 10;
        this.titleLabelY = 6;
        this.inventoryLabelX = -1000;
        this.inventoryLabelY = -1000;
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        guiGraphics.blit(TEXTURE, x, y, 0, 0, PANEL_WIDTH, this.imageHeight);
        guiGraphics.blit(BACKPACK_TEXTURE, x + PANEL_WIDTH, y, 0, 0, PANEL_WIDTH, this.imageHeight);

        int temperature = this.menu.getTemperature();
        int target = this.menu.getTargetTemperature();
        int status = this.menu.getStatus();

        // 状态点：顶栏那颗小铆钉按状态变色。
        guiGraphics.fill(x + 108, y + 9, x + 111, y + 12, statusColor(status));

        // 炉温尺：从下往上按火色分段铺，底下暗、顶上白。
        int fill = Mth.clamp(Math.round((float) temperature / BrickFurnaceBlockEntity.MAX_TEMPERATURE * GAUGE_HEIGHT), 0, GAUGE_HEIGHT);
        for (int i = 0; i < fill; i++) {
            int rowTemperature = Math.round((i + 0.5F) / GAUGE_HEIGHT * BrickFurnaceBlockEntity.MAX_TEMPERATURE);
            guiGraphics.fill(x + GAUGE_X, y + GAUGE_Y + GAUGE_HEIGHT - 1 - i,
                    x + GAUGE_X + GAUGE_WIDTH, y + GAUGE_Y + GAUGE_HEIGHT - i,
                    gaugeColor(rowTemperature));
        }

        // 底温标线：告诉玩家这炉料能把火顶到哪。
        if (target > 0) {
            int targetY = y + GAUGE_Y + GAUGE_HEIGHT
                    - Mth.clamp(Math.round((float) target / BrickFurnaceBlockEntity.MAX_TEMPERATURE * GAUGE_HEIGHT), 0, GAUGE_HEIGHT);
            guiGraphics.fill(x + GAUGE_X, targetY, x + GAUGE_X + GAUGE_WIDTH, targetY + 1, 0xCCB98C46);
            guiGraphics.fill(x + GAUGE_X - 2, targetY, x + GAUGE_X, targetY + 1, 0xFFD9B466);
        }

        // 500 / 900 / 1200 三条刻度；1500 的砖炉耐温红线画在贴图里。
        for (int tick : new int[]{500, 900, 1200}) {
            int tickY = y + GAUGE_Y + GAUGE_HEIGHT
                    - Math.round((float) tick / BrickFurnaceBlockEntity.MAX_TEMPERATURE * GAUGE_HEIGHT);
            guiGraphics.fill(x + GAUGE_X + GAUGE_WIDTH - 3, tickY,
                    x + GAUGE_X + GAUGE_WIDTH, tickY + 1, 0xAA6B5A40);
        }

        // 当前温度标线最后画，和底温线重合时压在上面。
        if (fill > 0) {
            int markerY = y + GAUGE_Y + GAUGE_HEIGHT - fill;
            guiGraphics.fill(x + GAUGE_X, markerY, x + GAUGE_X + GAUGE_WIDTH, markerY + 1, 0xFFFFF2C8);
            guiGraphics.fill(x + GAUGE_X + GAUGE_WIDTH, markerY - 1, x + GAUGE_X + GAUGE_WIDTH + 2, markerY + 2, 0xFFF8E7C0);
        }

        // 燃料条：只在正烧着时填，余量按这一根的燃烧时间算。
        int burn = this.menu.getBurnTime();
        int burnTotal = this.menu.getBurnTimeTotal();
        if (burn > 0 && burnTotal > 0) {
            int barFill = Mth.clamp(Math.round((float) burn / burnTotal * BAR_WIDTH), 0, BAR_WIDTH);
            guiGraphics.fill(x + BAR_X, y + BAR_Y, x + BAR_X + barFill, y + BAR_Y + BAR_HEIGHT, 0xFFE07A2A);
            guiGraphics.fill(x + BAR_X, y + BAR_Y, x + BAR_X + barFill, y + BAR_Y + 1, 0xFFFFC46A);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        int temperature = this.menu.getTemperature();
        int status = this.menu.getStatus();
        int statusColor = statusColor(status);
        String statusKey = statusKey(status);

        guiGraphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, PARCHMENT_COLOR, false);
        guiGraphics.drawCenteredString(this.font,
                Component.translatable("gui.forgecraft.brick_furnace.status." + statusKey).getString(),
                136, 8, statusColor);

        // 炉温
        guiGraphics.drawString(this.font, Component.translatable("gui.forgecraft.brick_furnace.temperature"),
                44, 24, LABEL_COLOR, false);
        guiGraphics.drawString(this.font, String.format(Locale.ROOT, "%,d °C", temperature),
                44, 33, temperatureTextColor(temperature), false);
        guiGraphics.drawString(this.font,
                Component.translatable("gui.forgecraft.brick_furnace.fire_color",
                        Component.translatable("gui.forgecraft.fire_color." + fireColorKey(temperature)).getString()),
                44, 46, 0xFFB99A62, false);

        // 燃料
        guiGraphics.drawString(this.font, Component.translatable("gui.forgecraft.brick_furnace.fuel"),
                44, 64, LABEL_COLOR, false);
        ItemStack fuel = this.menu.getFuelStack();
        boolean lit = this.menu.isLit();
        int fuelHeat = this.menu.getFuelHeat();
        int burn = this.menu.getBurnTime();
        int burnTotal = this.menu.getBurnTimeTotal();

        if (fuel.isEmpty() && !lit) {
            guiGraphics.drawString(this.font, Component.translatable("gui.forgecraft.brick_furnace.no_fuel"),
                    66, 76, MUTED_COLOR, false);
            guiGraphics.drawString(this.font, Component.translatable("gui.forgecraft.brick_furnace.no_heat"),
                    66, 87, MUTED_COLOR, false);
            guiGraphics.drawString(this.font, "—", 66, 105, MUTED_COLOR, false);
        } else {
            if (fuel.isEmpty()) {
                guiGraphics.drawString(this.font,
                        Component.translatable("gui.forgecraft.brick_furnace.last_fuel"),
                        66, 76, 0xFFFFB24A, false);
            } else {
                String fuelLine = lit
                        ? Component.translatable("gui.forgecraft.brick_furnace.stored_fuel",
                                fuel.getHoverName().getString(), fuel.getCount()).getString()
                        : fuel.getHoverName().getString() + " ×" + fuel.getCount();
                guiGraphics.drawString(this.font, fuelLine, 66, 76, PARCHMENT_COLOR, false);
            }

            guiGraphics.drawString(this.font,
                    Component.translatable(lit
                                    ? "gui.forgecraft.brick_furnace.heat_current"
                                    : "gui.forgecraft.brick_furnace.heat",
                            fuelHeat),
                    66, 87, 0xFFB99A62, false);

            String timeText;
            if (lit && burnTotal > 0) {
                timeText = Component.translatable("gui.forgecraft.brick_furnace.burning",
                        formatTime(burn), formatTime(burnTotal)).getString();
            } else if (burnTotal > 0) {
                timeText = Component.translatable("gui.forgecraft.brick_furnace.ready", formatTime(burnTotal)).getString();
            } else {
                timeText = "—";
            }
            guiGraphics.drawString(this.font, timeText, 66, 105, LABEL_COLOR, false);
        }

        // 状态一句话与操作提示
        guiGraphics.drawString(this.font, Component.translatable("gui.forgecraft.brick_furnace.status_label"),
                14, 121, LABEL_COLOR, false);
        guiGraphics.drawString(this.font,
                Component.translatable("gui.forgecraft.brick_furnace.line." + statusKey),
                38, 121, statusColor, false);
        guiGraphics.drawString(this.font, Component.translatable("gui.forgecraft.brick_furnace.hint"),
                14, 136, HINT_COLOR, false);

        // 右侧背包
        guiGraphics.drawString(this.font, Component.translatable("gui.forgecraft.brick_furnace.backpack"),
                184, 6, PARCHMENT_COLOR, false);
        guiGraphics.drawString(this.font, this.playerInventoryTitle, 184, 24, LABEL_COLOR, false);
        guiGraphics.drawString(this.font, Component.translatable("gui.forgecraft.brick_furnace.backpack_hint"),
                184, 124, HINT_COLOR, false);
    }

    private static String statusKey(int status) {
        return switch (status) {
            case BrickFurnaceBlockEntity.STATUS_FUELED -> "fueled";
            case BrickFurnaceBlockEntity.STATUS_LIT -> "lit";
            case BrickFurnaceBlockEntity.STATUS_COOLING -> "cooling";
            default -> "empty";
        };
    }

    private static int statusColor(int status) {
        return switch (status) {
            case BrickFurnaceBlockEntity.STATUS_FUELED -> 0xFFD9A441;
            case BrickFurnaceBlockEntity.STATUS_LIT -> 0xFFFF9A3C;
            case BrickFurnaceBlockEntity.STATUS_COOLING -> 0xFFB45A3C;
            default -> 0xFF8A8A8A;
        };
    }

    private static String fireColorKey(int temperature) {
        if (temperature < 100) {
            return "cold";
        }
        if (temperature < 500) {
            return "dark";
        }
        if (temperature < 700) {
            return "dark_red";
        }
        if (temperature < 800) {
            return "cherry";
        }
        if (temperature < 900) {
            return "orange_red";
        }
        if (temperature < 1050) {
            return "orange_yellow";
        }
        if (temperature < 1250) {
            return "yellow_white";
        }
        if (temperature < 1450) {
            return "white";
        }
        return "bright_white";
    }

    private static int gaugeColor(int temperature) {
        if (temperature < 100) {
            return 0xFF3A1A12;
        }
        if (temperature < 300) {
            return 0xFF4A2014;
        }
        if (temperature < 500) {
            return 0xFF5E2616;
        }
        if (temperature < 700) {
            return 0xFF742414;
        }
        if (temperature < 800) {
            return 0xFF9C2E18;
        }
        if (temperature < 900) {
            return 0xFFC9451C;
        }
        if (temperature < 1050) {
            return 0xFFF08A24;
        }
        if (temperature < 1250) {
            return 0xFFFFC24A;
        }
        if (temperature < 1450) {
            return 0xFFFFF0C0;
        }
        return 0xFFFFFFFF;
    }

    private static int temperatureTextColor(int temperature) {
        if (temperature < 100) {
            return 0xFF9AA4B0;
        }
        if (temperature < 500) {
            return 0xFFB08A70;
        }
        if (temperature < 700) {
            return 0xFFD05A3A;
        }
        if (temperature < 800) {
            return 0xFFE06A3A;
        }
        if (temperature < 900) {
            return 0xFFFF8A3A;
        }
        if (temperature < 1050) {
            return 0xFFFFB24A;
        }
        if (temperature < 1250) {
            return 0xFFFFD780;
        }
        if (temperature < 1450) {
            return 0xFFFFF0C0;
        }
        return 0xFFFFFFFF;
    }

    private static String formatTime(int ticks) {
        int seconds = Math.max(0, ticks) / 20;
        return String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
    }
}
