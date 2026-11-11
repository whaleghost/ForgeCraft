package com.forgecraft.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import com.forgecraft.ForgeCraftConfig;
import com.forgecraft.block.ForgeAnvilBlockEntity;
import com.forgecraft.core.ForgeData;
import com.forgecraft.core.ForgeDataUtils;
import com.forgecraft.core.ForgeMark;
import com.forgecraft.forge.ForgeActions;
import com.forgecraft.item.BladeCoreItem;
import com.forgecraft.menu.ForgeActionPayload;
import com.forgecraft.menu.ForgeAnvilMenu;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Forge anvil GUI. The anvil only hammers, repairs and stamps marks: heat comes
 * from a neighbouring hearth, the bellows is a block in the world and the quench
 * barrel is where the session is resolved.
 */
public class ForgeAnvilScreen extends AbstractContainerScreen<ForgeAnvilMenu> {
    private static final int PANEL = 0xFF2B2B2B;
    private static final int PANEL_DARK = 0xFF1B1B1B;
    private static final int SLOT_BG = 0xFF373737;
    private static final int SLOT_BORDER = 0xFF8B8B8B;
    private static final int TEXT = 0xFFE8E8E8;
    private static final int TEXT_DIM = 0xFFA0A0A0;
    private static final int BAR_BG = 0xFF3A3A3A;
    private static final int BUTTON = 0xFF444444;
    private static final int BUTTON_HOVER = 0xFF5E5E5E;
    private static final int BUTTON_BORDER = 0xFF9A9A9A;
    private static final int GOLD = 0xFFD4AF37;
    private static final int RED = 0xFFD96A6A;
    private static final int GREEN = 0xFF6FBF73;

    private final List<ButtonDef> buttons = new ArrayList<>();

    public ForgeAnvilScreen(ForgeAnvilMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 200;
        this.imageHeight = 252;
        this.inventoryLabelY = 162;
        this.titleLabelY = 4;
    }

    private record ButtonDef(int x, int y, int w, int h, Component label, int action, int value) {
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        graphics.fill(x, y, x + this.imageWidth, y + this.imageHeight, PANEL_DARK);
        graphics.fill(x + 2, y + 2, x + this.imageWidth - 2, y + this.imageHeight - 2, PANEL);

        for (int i = 0; i < ForgeAnvilMenu.SLOT_COUNT; i++) {
            drawSlot(graphics, x + 20, y + 10 + i * 22);
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlot(graphics, x + 20 + col * 18, y + 174 + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            drawSlot(graphics, x + 20 + col * 18, y + 232);
        }

        int barX = x + 52;
        int barW = 136;
        int heat = this.menu.data(ForgeAnvilBlockEntity.DATA_HEAT);
        int hearthMax = this.menu.data(ForgeAnvilBlockEntity.DATA_HEARTH_MAX);
        boolean hearthLit = this.menu.data(ForgeAnvilBlockEntity.DATA_HEARTH_LIT) == 1;
        int progress = this.menu.data(ForgeAnvilBlockEntity.DATA_PROGRESS);
        int quality = this.menu.data(ForgeAnvilBlockEntity.DATA_QUALITY);
        int cracks = this.menu.data(ForgeAnvilBlockEntity.DATA_CRACKS);
        boolean core = isCore();

        graphics.drawString(this.font, Component.translatable("gui.forgecraft.rank",
                this.menu.data(ForgeAnvilBlockEntity.DATA_RANK),
                this.menu.data(ForgeAnvilBlockEntity.DATA_CAP)), barX, y + 12, GOLD, false);
        graphics.drawString(this.font, Component.translatable("gui.forgecraft.tier",
                Component.translatable(this.menu.tier().translationKey())), barX, y + 22, TEXT_DIM, false);

        int heatColor = heat < 40 ? 0xFF4A90D9 : heat <= 80 ? 0xFFE08A2B : RED;
        graphics.drawString(this.font, Component.translatable("gui.forgecraft.heat", heat,
                hearthLit ? hearthMax : 0, hearthLit ? Component.translatable("gui.forgecraft.hearth_on")
                        : Component.translatable("gui.forgecraft.hearth_off")),
                barX, y + 32, heatColor, false);
        drawBar(graphics, barX, y + 42, barW, 6, heat / (float) Math.max(1, hearthLit ? hearthMax : 100), heatColor);

        graphics.drawString(this.font, Component.translatable("gui.forgecraft.progress", progress),
                barX, y + 50, progress >= 100 ? GOLD : TEXT, false);
        drawBar(graphics, barX, y + 60, barW, 6, Math.min(1.0F, progress / 130.0F), 0xFFC8A050);

        graphics.drawString(this.font, Component.translatable("gui.forgecraft.quality", quality,
                this.menu.data(ForgeAnvilBlockEntity.DATA_COMBO)), barX, y + 68, TEXT, false);
        drawBar(graphics, barX, y + 78, barW, 6, quality / 100.0F, GREEN);

        if (!core && !this.menu.weapon().isEmpty() && this.menu.state() == 0) {
            drawStrikeBar(graphics, barX, y + 84, barW);
        }

        Component stats = Component.translatable("gui.forgecraft.stats", cracks, ForgeData.MAX_CRACKS,
                ForgeDataUtils.getOrEmpty(this.menu.weapon()).weldCount(), ForgeData.MAX_WELDS);
        graphics.drawString(this.font, stats, barX, y + 96, cracks > 0 ? RED : TEXT_DIM, false);

        Component hint = this.hint();
        if (hint != null) {
            graphics.drawString(this.font, hint, barX, y + 106, this.hintColor(), false);
        }

        this.buttons.clear();
        this.buildButtons(x, y);
        for (ButtonDef button : this.buttons) {
            drawButton(graphics, button, mouseX, mouseY);
        }
    }

    private Component hint() {
        ItemStack weapon = this.menu.weapon();
        if (weapon.isEmpty()) {
            return Component.translatable("gui.forgecraft.hint_empty");
        }
        if (isCore()) {
            return Component.translatable("gui.forgecraft.hint_core");
        }
        int heat = this.menu.data(ForgeAnvilBlockEntity.DATA_HEAT);
        int progress = this.menu.data(ForgeAnvilBlockEntity.DATA_PROGRESS);
        boolean hearthLit = this.menu.data(ForgeAnvilBlockEntity.DATA_HEARTH_LIT) == 1;
        boolean barrel = this.menu.data(ForgeAnvilBlockEntity.DATA_BARREL) == 1;
        int cooldown = this.menu.data(ForgeAnvilBlockEntity.DATA_BELLOWS_COOLDOWN);
        if (!hearthLit) {
            return Component.translatable("gui.forgecraft.hint_no_hearth");
        }
        if (progress >= 100) {
            return barrel ? Component.translatable("gui.forgecraft.hint_quench")
                    : Component.translatable("gui.forgecraft.hint_no_barrel");
        }
        if (heat < 40) {
            return Component.translatable("gui.forgecraft.hint_cold");
        }
        if (cooldown > 0) {
            return Component.translatable("gui.forgecraft.hint_bellows", (cooldown + 1) / 2);
        }
        return Component.translatable("gui.forgecraft.hint_strike");
    }

    private int hintColor() {
        return switch (this.menu.state()) {
            case 1 -> GOLD;
            default -> this.menu.weapon().isEmpty() ? TEXT_DIM : 0xFFE0C070;
        };
    }

    private boolean isCore() {
        ItemStack weapon = this.menu.weapon();
        return !weapon.isEmpty() && weapon.getItem() instanceof BladeCoreItem && BladeCoreItem.coreData(weapon) != null;
    }

    private void drawStrikeBar(GuiGraphics graphics, int x, int y, int width) {
        graphics.fill(x, y, x + width, y + 10, BAR_BG);
        int center = this.menu.data(ForgeAnvilBlockEntity.DATA_CENTER);
        int good = ForgeCraftConfig.GOOD_WINDOW.get();
        int perfect = ForgeCraftConfig.PERFECT_WINDOW.get();
        fillZone(graphics, x, y, width, center, good, 0xFF6B5A2A);
        fillZone(graphics, x, y, width, center, perfect, GOLD);
        int marker = this.menu.data(ForgeAnvilBlockEntity.DATA_MARKER);
        int markerX = x + marker * width / 100;
        graphics.fill(markerX - 1, y - 2, markerX + 1, y + 12, 0xFFFFFFFF);
    }

    private void fillZone(GuiGraphics graphics, int x, int y, int width, int center, int halfWidth, int color) {
        int from = Math.max(0, center - halfWidth);
        int to = Math.min(100, center + halfWidth);
        graphics.fill(x + from * width / 100, y + 2, x + to * width / 100, y + 8, color);
    }

    private void drawBar(GuiGraphics graphics, int x, int y, int width, int height, float fill, int color) {
        graphics.fill(x, y, x + width, y + height, BAR_BG);
        int filled = (int) (width * Math.max(0.0F, Math.min(1.0F, fill)));
        if (filled > 0) {
            graphics.fill(x, y, x + filled, y + height, color);
        }
    }

    private void drawSlot(GuiGraphics graphics, int x, int y) {
        graphics.fill(x - 1, y - 1, x + 17, y + 17, SLOT_BORDER);
        graphics.fill(x, y, x + 16, y + 16, SLOT_BG);
    }

    private void drawButton(GuiGraphics graphics, ButtonDef button, int mouseX, int mouseY) {
        boolean hover = mouseX >= button.x && mouseX < button.x + button.w
                && mouseY >= button.y && mouseY < button.y + button.h;
        graphics.fill(button.x, button.y, button.x + button.w, button.y + button.h, hover ? BUTTON_HOVER : BUTTON);
        graphics.fill(button.x, button.y, button.x + button.w, button.y + 1, BUTTON_BORDER);
        graphics.drawCenteredString(this.font, button.label, button.x + button.w / 2, button.y + 3, TEXT);
    }

    private void buildButtons(int x, int y) {
        int left = x + 52;
        int right = x + 122;
        int width = 66;
        int height = 16;
        int row1 = y + 118;
        int row2 = y + 136;
        int row3 = y + 154;

        if (this.menu.state() == 1) {
            for (int i = 0; i < 3; i++) {
                ForgeMark mark = this.menu.choice(i);
                Component label = mark == null ? Component.literal("-") : Component.translatable(mark.translationKey());
                this.buttons.add(new ButtonDef(left, row1 + i * 18, width + 66, height, label, ForgeActions.SELECT_MARK, i));
            }
            return;
        }

        ItemStack weapon = this.menu.weapon();
        if (weapon.isEmpty()) {
            return;
        }
        if (isCore()) {
            this.buttons.add(new ButtonDef(left, row1, width, height, Component.translatable("gui.forgecraft.reforge"), ForgeActions.REFORGE, 0));
            this.buttons.add(new ButtonDef(right, row1, width, height, Component.translatable("gui.forgecraft.restore"), ForgeActions.RESTORE, 0));
            this.buttons.add(new ButtonDef(left, row2, width, height, Component.translatable("gui.forgecraft.deenchant"), ForgeActions.DEENCHANT, 0));
            return;
        }

        this.buttons.add(new ButtonDef(left, row1, width, height, Component.translatable("gui.forgecraft.strike"), ForgeActions.STRIKE, -1));
        if (!ForgeDataUtils.isForged(weapon)) {
            return;
        }
        this.buttons.add(new ButtonDef(right, row1, width, height, Component.translatable("gui.forgecraft.repair"), ForgeActions.REPAIR, 0));
        this.buttons.add(new ButtonDef(left, row2, width, height, Component.translatable("gui.forgecraft.weld"), ForgeActions.WELD, 0));
        this.buttons.add(new ButtonDef(right, row2, width, height, Component.translatable("gui.forgecraft.normalize"), ForgeActions.NORMALIZE, 0));
        this.buttons.add(new ButtonDef(left, row3, width, height, Component.translatable("gui.forgecraft.deenchant"), ForgeActions.DEENCHANT, 0));
        if (ForgeDataUtils.getOrEmpty(weapon).rank() >= 7) {
            this.buttons.add(new ButtonDef(right, row3, width, height, Component.translatable("gui.forgecraft.promote"), ForgeActions.PROMOTE, 0));
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (ButtonDef def : this.buttons) {
            if (mouseX >= def.x && mouseX < def.x + def.w && mouseY >= def.y && mouseY < def.y + def.h) {
                int value = def.action == ForgeActions.STRIKE
                        ? this.menu.data(ForgeAnvilBlockEntity.DATA_MARKER) : def.value;
                PacketDistributor.sendToServer(new ForgeActionPayload(this.menu.containerId, def.action, value));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
