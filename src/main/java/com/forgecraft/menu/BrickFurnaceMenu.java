package com.forgecraft.menu;

import com.forgecraft.block.BrickFurnaceBlockEntity;
import com.forgecraft.registry.ModBlocks;
import com.forgecraft.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * 砖炉的炉门。
 *
 * <p>只有一个燃料格：界面里能放能取，只收烧得着的东西。
 * 温度、燃烧进度、状态都走 {@link ContainerData}，每 tick 由服务端推给客户端。
 */
public class BrickFurnaceMenu extends AbstractContainerMenu {
    private final ContainerData data;
    private final ContainerLevelAccess access;

    /** 背包区：三行主背包与快捷栏的槽位左上角，以及“物品栏”标题的位置。 */
    public static final int INVENTORY_X = 8;
    public static final int INVENTORY_ROW_Y = 140;
    public static final int HOTBAR_Y = 198;
    public static final int INVENTORY_LABEL_Y = 128;

    /** 服务端：数据直接读炉子，槽位也挂在炉子上。 */
    public BrickFurnaceMenu(int containerId, Inventory playerInventory, BrickFurnaceBlockEntity furnace) {
        this(containerId, playerInventory, furnace.getBlockPos(), furnace, furnace.createData());
    }

    /** 客户端：燃料槽与数据结构由原版同步包填充。 */
    public BrickFurnaceMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf buf) {
        this(containerId, playerInventory, buf.readBlockPos(),
                new SimpleContainer(1),
                new SimpleContainerData(BrickFurnaceBlockEntity.DATA_COUNT));
    }

    private BrickFurnaceMenu(int containerId, Inventory playerInventory, BlockPos pos, Container fuel, ContainerData data) {
        super(ModMenus.BRICK_FURNACE.get(), containerId);
        this.data = data;
        this.access = ContainerLevelAccess.create(playerInventory.player.level(), pos);

        // 燃料格：只收烧得着的东西，能放能拿；燃料在点火时预付。
        this.addSlot(new Slot(fuel, 0, 44, 76) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return BrickFurnaceBlockEntity.isFuel(stack);
            }
        });

        // 玩家背包接在炉门下面：三行主背包 + 一行快捷栏。
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                this.addSlot(new Slot(playerInventory, column + row * 9 + 9,
                        INVENTORY_X + column * 18, INVENTORY_ROW_Y + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            this.addSlot(new Slot(playerInventory, column, INVENTORY_X + column * 18, HOTBAR_Y));
        }

        this.addDataSlots(data);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }

        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();

        if (index == 0) {
            // 燃料格 -> 背包
            if (!this.moveItemStackTo(stack, 1, 37, true)) {
                return ItemStack.EMPTY;
            }
        } else if (BrickFurnaceBlockEntity.isFuel(stack) && this.moveItemStackTo(stack, 0, 1, false)) {
            // 背包里的燃料 -> 燃料格
        } else if (index < 28) {
            if (!this.moveItemStackTo(stack, 28, 37, false)) {
                return ItemStack.EMPTY;
            }
        } else if (!this.moveItemStackTo(stack, 1, 28, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == copy.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(this.access, player, ModBlocks.BRICK_FURNACE.get());
    }

    public int getTemperature() {
        return data.get(BrickFurnaceBlockEntity.DATA_TEMPERATURE);
    }

    public int getFuelHeat() {
        return data.get(BrickFurnaceBlockEntity.DATA_FUEL_HEAT);
    }

    public int getBurnTime() {
        return data.get(BrickFurnaceBlockEntity.DATA_BURN_TIME);
    }

    public int getBurnTimeTotal() {
        return data.get(BrickFurnaceBlockEntity.DATA_BURN_TIME_TOTAL);
    }

    public boolean isLit() {
        return data.get(BrickFurnaceBlockEntity.DATA_LIT) != 0;
    }

    public int getStatus() {
        return data.get(BrickFurnaceBlockEntity.DATA_STATUS);
    }

    public int getFuelCount() {
        return data.get(BrickFurnaceBlockEntity.DATA_FUEL_COUNT);
    }

    public int getTargetTemperature() {
        return data.get(BrickFurnaceBlockEntity.DATA_TARGET_TEMPERATURE);
    }

    public ItemStack getFuelStack() {
        return this.getSlot(0).getItem();
    }
}
