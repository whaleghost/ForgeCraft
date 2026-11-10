package com.forgecraft.menu;

import javax.annotation.Nullable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import com.forgecraft.block.ForgeAnvilBlockEntity;
import com.forgecraft.core.ForgeAnvilTier;
import com.forgecraft.core.ForgeDataUtils;
import com.forgecraft.core.ForgeMark;
import com.forgecraft.core.FuelRegistry;
import com.forgecraft.item.BladeCoreItem;
import com.forgecraft.registry.ModItems;
import com.forgecraft.registry.ModMenus;
import com.forgecraft.registry.ModTags;

/**
 * Six forge slots plus the synced session data. All actions are validated on the
 * server inside {@link ForgeAnvilBlockEntity}.
 */
public class ForgeAnvilMenu extends AbstractContainerMenu {
    public static final int SLOT_COUNT = 6;
    public static final int PLAYER_START = SLOT_COUNT;
    public static final int PLAYER_END = PLAYER_START + 36;

    private final Container container;
    private final ContainerData data;
    private final Player player;
    @Nullable
    private final ForgeAnvilBlockEntity blockEntity;

    /** Client side constructor. */
    public ForgeAnvilMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, null, new SimpleContainer(SLOT_COUNT),
                new SimpleContainerData(ForgeAnvilBlockEntity.DATA_COUNT));
    }

    /** Server side constructor. */
    public ForgeAnvilMenu(int containerId, Inventory playerInventory, ForgeAnvilBlockEntity blockEntity) {
        this(containerId, playerInventory, blockEntity, blockEntity, blockEntity.getDataAccess());
    }

    private ForgeAnvilMenu(int containerId, Inventory playerInventory, @Nullable ForgeAnvilBlockEntity blockEntity,
                           Container container, ContainerData data) {
        super(ModMenus.FORGE_ANVIL.get(), containerId);
        this.blockEntity = blockEntity;
        this.container = container;
        this.data = data;
        this.player = playerInventory.player;
        checkContainerSize(container, SLOT_COUNT);
        container.startOpen(playerInventory.player);

        this.addSlot(new Slot(container, ForgeAnvilBlockEntity.SLOT_WEAPON, 20, 10) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return ForgeDataUtils.isForgeable(stack) || stack.getItem() instanceof BladeCoreItem;
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        this.addSlot(new Slot(container, ForgeAnvilBlockEntity.SLOT_FUEL, 20, 30) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return FuelRegistry.isFuel(stack);
            }
        });
        this.addSlot(new Slot(container, ForgeAnvilBlockEntity.SLOT_CATALYST, 20, 50) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(ModTags.CATALYSTS);
            }
        });
        this.addSlot(new Slot(container, ForgeAnvilBlockEntity.SLOT_QUENCH, 20, 70) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(ModTags.QUENCH_MEDIA);
            }
        });
        this.addSlot(new Slot(container, ForgeAnvilBlockEntity.SLOT_AUX, 20, 90) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(ModTags.FORGE_MATERIALS) || stack.is(ModTags.REPAIR_MATERIALS)
                        || stack.is(ModItems.STARFIRE_CRYSTAL.get()) || stack.is(ModItems.CLOCKWORK_OF_REGRET.get())
                        || ForgeDataUtils.isForgeable(stack);
            }
        });
        this.addSlot(new Slot(container, ForgeAnvilBlockEntity.SLOT_MEDIA, 20, 110) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(ModTags.MEMORY_MEDIA) || stack.is(ModTags.HIGH_PURITY_EMBER_DUST);
            }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 20 + col * 18, 162 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 20 + col * 18, 220));
        }

        this.addDataSlots(data);
    }

    public boolean isFor(ForgeAnvilBlockEntity be) {
        return this.blockEntity == be;
    }

    public int data(int index) {
        return this.data.get(index);
    }

    public int state() {
        return this.data.get(ForgeAnvilBlockEntity.DATA_STATE);
    }

    public ForgeAnvilTier tier() {
        int ordinal = this.data.get(ForgeAnvilBlockEntity.DATA_TIER);
        ForgeAnvilTier[] values = ForgeAnvilTier.values();
        return values[Math.max(0, Math.min(ordinal, values.length - 1))];
    }

    @Nullable
    public ForgeMark choice(int index) {
        int ordinal = this.data.get(ForgeAnvilBlockEntity.DATA_CHOICE_0 + index);
        if (ordinal <= 0) {
            return null;
        }
        ForgeMark[] values = ForgeMark.values();
        int i = ordinal - 1;
        return i >= 0 && i < values.length ? values[i] : null;
    }

    public ItemStack weapon() {
        return this.getSlot(ForgeAnvilBlockEntity.SLOT_WEAPON).getItem();
    }

    public ItemStack auxiliary() {
        return this.getSlot(ForgeAnvilBlockEntity.SLOT_AUX).getItem();
    }

    public void handleAction(int action, int value) {
        if (this.blockEntity != null && this.player instanceof ServerPlayer serverPlayer) {
            this.blockEntity.handleAction(serverPlayer, action, value);
        }
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.container.stopOpen(player);
        if (this.blockEntity != null) {
            this.blockEntity.onMenuClosed(player);
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return this.container.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();
            if (index < SLOT_COUNT) {
                if (!this.moveItemStackTo(stack, PLAYER_START, PLAYER_END, true)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(stack, 0, SLOT_COUNT, false)) {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return result;
    }

    /** Convenience for the screen: whether the weapon slot has enchantments. */
    public boolean weaponHasEnchantments() {
        ItemStack stack = this.weapon();
        return !stack.isEmpty() && stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).isEmpty() == false;
    }
}