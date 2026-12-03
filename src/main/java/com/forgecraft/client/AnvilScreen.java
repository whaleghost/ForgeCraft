package com.forgecraft.client;

import com.forgecraft.forging.ForgeType;
import com.forgecraft.menu.AnvilMenu;
import com.forgecraft.registry.ModItems;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 砧的界面：一排七件、一格料/件、下面背包。
 *
 * <p>底图是 {@code textures/gui/anvil.png}，配色与凹槽画法照着砖炉那张取样
 * （见 {@code tools/generate_gui.py}），所以两张界面是一套：同样的煤黑面板、黄铜边、
 * 右上角一块下沉的铭牌。铭牌里写当前选的件，跟炉门那颗“空炉/燃烧中”同一个位置。
 *
 * <p>石砧上甲片是灰的：看得见、点不动、悬停写“要锻砧”。不藏起来，是因为藏起来什么也教不会。
 */
public class AnvilScreen extends AbstractContainerScreen<AnvilMenu> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("forgecraft", "textures/gui/anvil.png");

    private static final int IMAGE_WIDTH = 176;
    private static final int IMAGE_HEIGHT = 180;

    /** 铭牌中心，与贴图里那块凹槽对齐。 */
    private static final int PLATE_CENTER_X = 136;
    private static final int PLATE_TEXT_Y = 9;

    private static final int BRASS = 0xFFB98C46;
    private static final int LABEL_COLOR = 0xFF9A8B72;
    private static final int MUTED_COLOR = 0xFF8A7A64;
    private static final int PARCHMENT_COLOR = 0xFFE8D9B8;

    /**
     * 剪影的三个色：只取原版物品的形状，材质本身的明暗和颜色一律抹掉。
     * 拿的是 {@code RenderSystem.setShaderColor} 的全局调色——物品贴图在形状外是透明的，
     * 压成一种颜色之后剩下的就是轮廓。
     */
    private static final float[] SIL = {0.62F, 0.48F, 0.26F};
    private static final float[] SIL_HOVER = {0.88F, 0.73F, 0.44F};
    private static final float[] SIL_OFF = {0.20F, 0.16F, 0.12F};
    /** 选不中的那一格再压一层暗：光靠调色还是像“另一件”，压一层才像“锁着”。 */
    private static final int OFF_WASH = 0x48000000;

    public AnvilScreen(AnvilMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = IMAGE_WIDTH;
        this.imageHeight = IMAGE_HEIGHT;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);

        int hovered = typeButtonAt(mouseX, mouseY);
        ForgeType type = ForgeType.byIndex(hovered);
        if (type != null) {
            List<Component> lines = new ArrayList<>();
            lines.add(type.displayName());
            if (!this.menu.isTypeSelectable(hovered)) {
                lines.add(Component.translatable("gui.forgecraft.anvil.needs_forge_anvil")
                        .withStyle(ChatFormatting.GRAY));
            }
            guiGraphics.renderTooltip(this.font, lines, Optional.empty(), mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        guiGraphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, IMAGE_WIDTH, IMAGE_HEIGHT);
        drawTypeButtons(guiGraphics, mouseX, mouseY);
    }

    /** 底图里已经画好七个凹槽，这里只叠剪影、选中框与悬停提亮。 */
    private void drawTypeButtons(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        int step = AnvilMenu.TYPE_BUTTON_SIZE + AnvilMenu.TYPE_BUTTON_GAP;
        int size = AnvilMenu.TYPE_BUTTON_SIZE;
        for (int index = 0; index < ForgeType.count(); index++) {
            int bx = this.leftPos + AnvilMenu.TYPE_ROW_X + index * step;
            int by = this.topPos + AnvilMenu.TYPE_ROW_Y;

            boolean selectable = this.menu.isTypeSelectable(index);
            boolean selected = this.menu.getSelectedTypeIndex() == index;
            boolean hovered = mouseX >= bx && mouseX < bx + size && mouseY >= by && mouseY < by + size;

            // 选不中的那件压得更暗：剪影还在，颜色退到几乎只剩形状。
            float[] tint = !selectable ? SIL_OFF : (hovered || selected ? SIL_HOVER : SIL);

            ForgeType type = ForgeType.byIndex(index);
            Item icon = type == null ? null : type.icon();
            if (icon == null && type == ForgeType.ANVIL_SEAT) {
                // 砧具座已经有自己的物品剪影，不再挂问号。
                icon = ModItems.ANVIL_SEAT.get();
            }
            if (icon != null) {
                RenderSystem.setShaderColor(tint[0], tint[1], tint[2], 1.0F);
                guiGraphics.renderItem(new ItemStack(icon), bx + 1, by + 1);
                RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            } else {
                // 以后再有没样子的件，先挂一个问号兜底（docs/锻打与强化.md §3.0）。
                guiGraphics.drawString(this.font, "?", bx + 6, by + 5, argb(tint), false);
            }

            if (selected) {
                // 选中的那一格套一圈黄铜，和铭牌里的字对得上。
                frame(guiGraphics, bx - 1, by - 1, size + 2, size + 2, BRASS);
            }
            if (!selectable) {
                guiGraphics.fill(bx, by, bx + size, by + size, OFF_WASH);
            }
        }
    }

    private static int argb(float[] color) {
        int r = Math.round(color[0] * 255.0F);
        int g = Math.round(color[1] * 255.0F);
        int b = Math.round(color[2] * 255.0F);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static void frame(GuiGraphics guiGraphics, int x, int y, int width, int height, int color) {
        guiGraphics.fill(x, y, x + width, y + 1, color);
        guiGraphics.fill(x, y + height - 1, x + width, y + height, color);
        guiGraphics.fill(x, y, x + 1, y + height, color);
        guiGraphics.fill(x + width - 1, y, x + width, y + height, color);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, PARCHMENT_COLOR, false);

        ForgeType selected = ForgeType.byIndex(this.menu.getSelectedTypeIndex());
        guiGraphics.drawCenteredString(this.font,
                selected == null ? Component.translatable("gui.forgecraft.anvil.no_type") : selected.displayName(),
                PLATE_CENTER_X, PLATE_TEXT_Y, selected == null ? MUTED_COLOR : PARCHMENT_COLOR);

        guiGraphics.drawString(this.font, this.playerInventoryTitle,
                AnvilMenu.INVENTORY_X, AnvilMenu.INVENTORY_LABEL_Y, LABEL_COLOR, false);
    }

    /**
     * 类型按钮走原版那条“容器按钮”的路：客户端只发下标，服务端在
     * {@link AnvilMenu#clickMenuButton} 里判能不能换。
     */
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int index = typeButtonAt(mouseX, mouseY);
        if (index >= 0) {
            if (this.minecraft != null && this.minecraft.gameMode != null && this.menu.isTypeSelectable(index)) {
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, index);
                this.minecraft.getSoundManager().play(
                        SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** 鼠标落在第几个类型按钮上；没落在按钮上给 -1。 */
    private int typeButtonAt(double mouseX, double mouseY) {
        int rowY = this.topPos + AnvilMenu.TYPE_ROW_Y;
        int size = AnvilMenu.TYPE_BUTTON_SIZE;
        if (mouseY < rowY || mouseY >= rowY + size) {
            return -1;
        }
        int step = size + AnvilMenu.TYPE_BUTTON_GAP;
        for (int index = 0; index < ForgeType.count(); index++) {
            int bx = this.leftPos + AnvilMenu.TYPE_ROW_X + index * step;
            if (mouseX >= bx && mouseX < bx + size) {
                return index;
            }
        }
        return -1;
    }
}
