package com.forgecraft.client;

import com.forgecraft.block.BrickFurnaceBlockEntity;
import com.forgecraft.menu.BrickFurnaceMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

import java.util.Locale;

/**
 * 砖炉的炉门：上半是炉温尺与读数，下半是背包。
 *
 * <p>炉门里三格：料在左、燃料在中、回火在右。燃料块只留“底温”这一个读数，
 * 燃烧剩余时间只看进度条；燃料名、剩几分几秒这类描述一律不画。回火格只画一条
 * 进度条与“待取”，火候词不画在这里。料的火候不画在这里，看它的悬停。
 * 炉门底部也不再写状态行与操作提示。
 * 尺子是固定 0–1700，不随料换；这一炉此刻能到的温度（燃料底温 + 鼓风）
 * 在尺上画一道金线，当前温度画到哪，一眼能看出还差多少。
 *
 * <p>燃料格可放可取，点火用打火石；燃料在点火时预付。
 */
public class BrickFurnaceScreen extends AbstractContainerScreen<BrickFurnaceMenu> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("forgecraft", "textures/gui/brick_furnace.png");

    /** 上半炉门 122，下半背包 98；炉门底部不再有状态行与操作提示。 */
    private static final int IMAGE_WIDTH = 176;
    private static final int IMAGE_HEIGHT = 220;

    /** 炉温尺的内框。 */
    private static final int GAUGE_X = 14;
    private static final int GAUGE_Y = 28;
    private static final int GAUGE_WIDTH = 18;
    private static final int GAUGE_HEIGHT = 84;

    /** 三格的标签：料在左、燃料在中、回火在右，跟着槽位走。 */
    private static final int STOCK_LABEL_X = 44;
    private static final int FUEL_LABEL_X = 66;
    private static final int TEMPER_LABEL_X = 88;
    private static final int SLOT_LABEL_Y = 64;

    /** 底温读数：挪到燃烧条下面，给回火格让位。 */
    private static final int FUEL_HEAT_X = 90;
    private static final int FUEL_HEAT_Y = 106;

    /** 燃烧进度条：框画在贴图里，烧着时按这一根的剩余时间填。 */
    private static final int BAR_X = 68;
    private static final int BAR_Y = 97;
    private static final int BAR_WIDTH = 96;
    private static final int BAR_HEIGHT = 5;

    /** 回火进度条：框在贴图里（回火格右边），按 200 tick 填。 */
    private static final int TEMPER_BAR_X = 108;
    private static final int TEMPER_BAR_Y = 84;
    private static final int TEMPER_BAR_WIDTH = 55;
    private static final int TEMPER_BAR_HEIGHT = 5;

    private static final int LABEL_COLOR = 0xFF9A8B72;
    private static final int MUTED_COLOR = 0xFF8A7A64;
    private static final int PARCHMENT_COLOR = 0xFFE8D9B8;
    /** 没点火时底温只是预告，压暗一点。 */
    private static final int FUEL_HEAT_IDLE_COLOR = 0xFFB99A62;

    public BrickFurnaceScreen(BrickFurnaceMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = IMAGE_WIDTH;
        this.imageHeight = IMAGE_HEIGHT;
        this.titleLabelX = 10;
        this.titleLabelY = 6;
    }

    /**
     * 1.21 的 {@link AbstractContainerScreen} 不再自己画槽位提示，
     * 原版每个容器界面都在 render 末尾补一句 {@code renderTooltip}，这里照做；
     * 少了这一句，鼠标悬停在燃料或背包物品上就不会出物品信息。
     */
    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        guiGraphics.blit(TEXTURE, x, y, 0, 0, IMAGE_WIDTH, IMAGE_HEIGHT);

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

        // 目标温度标线：燃料底温 + 当前鼓风，告诉玩家这炉火还能往哪走。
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

        // 燃烧进度条：只在正烧着时填，余量按这一根的燃烧时间算，不再配时间文字。
        int burn = this.menu.getBurnTime();
        int burnTotal = this.menu.getBurnTimeTotal();
        if (burn > 0 && burnTotal > 0) {
            int barFill = Mth.clamp(Math.round((float) burn / burnTotal * BAR_WIDTH), 0, BAR_WIDTH);
            guiGraphics.fill(x + BAR_X, y + BAR_Y, x + BAR_X + barFill, y + BAR_Y + BAR_HEIGHT, 0xFFE07A2A);
            guiGraphics.fill(x + BAR_X, y + BAR_Y, x + BAR_X + barFill, y + BAR_Y + 1, 0xFFFFC46A);
        }

        // 回火进度条：回火格有件才画；火灭时停在原地，不倒退。
        if (this.menu.getSlot(BrickFurnaceMenu.SLOT_TEMPER).hasItem()) {
            int temper = this.menu.getTemperTicks();
            int temperFill = Mth.clamp(Math.round((float) temper
                    / BrickFurnaceBlockEntity.TEMPER_TICKS * TEMPER_BAR_WIDTH), 0, TEMPER_BAR_WIDTH);
            if (temperFill > 0) {
                boolean done = this.menu.isTemperDone();
                guiGraphics.fill(x + TEMPER_BAR_X, y + TEMPER_BAR_Y,
                        x + TEMPER_BAR_X + temperFill, y + TEMPER_BAR_Y + TEMPER_BAR_HEIGHT,
                        done ? 0xFFD9A64A : 0xFF9A6A30);
                guiGraphics.fill(x + TEMPER_BAR_X, y + TEMPER_BAR_Y,
                        x + TEMPER_BAR_X + temperFill, y + TEMPER_BAR_Y + 1,
                        done ? 0xFFFFE2A0 : 0xFFC89454);
            }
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

        // 三格的标签：料在左、燃料在中、回火在右；底温只属于燃料。
        guiGraphics.drawString(this.font, Component.translatable("gui.forgecraft.brick_furnace.stock"),
                STOCK_LABEL_X, SLOT_LABEL_Y, LABEL_COLOR, false);
        guiGraphics.drawString(this.font, Component.translatable("gui.forgecraft.brick_furnace.fuel"),
                FUEL_LABEL_X, SLOT_LABEL_Y, LABEL_COLOR, false);
        guiGraphics.drawString(this.font, Component.translatable("gui.forgecraft.brick_furnace.temper"),
                TEMPER_LABEL_X, SLOT_LABEL_Y, LABEL_COLOR, false);
        if (this.menu.isTemperDone()) {
            guiGraphics.drawString(this.font,
                    Component.translatable("gui.forgecraft.brick_furnace.temper.ready"),
                    TEMPER_BAR_X, 72, 0xFFF2C86A, false);
        }
        int fuelHeat = this.menu.getFuelHeat();
        if (fuelHeat > 0) {
            boolean lit = this.menu.isLit();
            guiGraphics.drawString(this.font,
                    Component.translatable("gui.forgecraft.brick_furnace.heat", fuelHeat),
                    FUEL_HEAT_X, FUEL_HEAT_Y,
                    lit ? temperatureTextColor(fuelHeat) : FUEL_HEAT_IDLE_COLOR, false);
        } else {
            guiGraphics.drawString(this.font,
                    Component.translatable("gui.forgecraft.brick_furnace.no_heat"),
                    FUEL_HEAT_X, FUEL_HEAT_Y, MUTED_COLOR, false);
        }

        // 炉门底部不再写状态行与操作提示；状态只看顶栏那颗铆钉和状态词。
        // 背包区只画原版“物品栏”标题，不再另写“背包”两个字。
        guiGraphics.drawString(this.font, this.playerInventoryTitle,
                BrickFurnaceMenu.INVENTORY_X, BrickFurnaceMenu.INVENTORY_LABEL_Y, LABEL_COLOR, false);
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
}
