package com.forgecraft.menu;

import com.forgecraft.block.BrickFurnaceBlockEntity;
import com.forgecraft.forging.StockHeat;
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
 * 砖炉的炉门：料格、燃料格、回火格与炉温读数。
 *
 * <p>三格都能放能取：料格只收能烧的料（一次一件），燃料格只收烧得着的东西，
 * 回火格只收待回火的件（一次一件）。温度、燃烧进度、回火进度与状态都走
 * {@link ContainerData}，每 tick 由服务端推给客户端；料的温度不在这里——
 * 它跟着料走，见 {@link StockHeat}。
 */
public class BrickFurnaceMenu extends AbstractContainerMenu {
    /** 菜单里的槽位顺序：0 燃料、1 料、2 回火；与方块实体的容器下标一致。 */
    public static final int SLOT_FUEL = 0;
    public static final int SLOT_STOCK = 1;
    public static final int SLOT_TEMPER = 2;

    /** 料格在左、燃料格在中、回火格在右；三格同高。 */
    public static final int STOCK_SLOT_X = 44;
    public static final int FUEL_SLOT_X = 66;
    public static final int TEMPER_SLOT_X = 88;
    public static final int SLOT_Y = 76;

    /** 背包区：三行主背包与快捷栏的槽位左上角，以及“物品栏”标题的位置。 */
    public static final int INVENTORY_X = 8;
    public static final int INVENTORY_ROW_Y = 140;
    public static final int HOTBAR_Y = 198;
    public static final int INVENTORY_LABEL_Y = 128;

    private final ContainerData data;
    private final ContainerLevelAccess access;

    /** 服务端：数据直接读炉子，槽位也挂在炉子上。 */
    public BrickFurnaceMenu(int containerId, Inventory playerInventory, BrickFurnaceBlockEntity furnace) {
        this(containerId, playerInventory, furnace.getBlockPos(), furnace, furnace.createData());
    }

    /** 客户端：三格与数据结构由原版同步包填充。 */
    public BrickFurnaceMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf buf) {
        this(containerId, playerInventory, buf.readBlockPos(),
                new SimpleContainer(3),
                new SimpleContainerData(BrickFurnaceBlockEntity.DATA_COUNT));
    }

    private BrickFurnaceMenu(int containerId, Inventory playerInventory, BlockPos pos,
                             Container container, ContainerData data) {
        super(ModMenus.BRICK_FURNACE.get(), containerId);
        this.data = data;
        this.access = ContainerLevelAccess.create(playerInventory.player.level(), pos);

        // 燃料格：只收烧得着的东西，能放能拿；燃料在点火时预付。
        this.addSlot(new Slot(container, BrickFurnaceBlockEntity.SLOT_FUEL, FUEL_SLOT_X, SLOT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return BrickFurnaceBlockEntity.isFuel(stack);
            }
        });

        // 料格：只收能烧的料，一次一件；烧着时炉子把它往炉温上推。
        this.addSlot(new Slot(container, BrickFurnaceBlockEntity.SLOT_STOCK, STOCK_SLOT_X, SLOT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return StockHeat.isHeatable(stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });

        // 回火格：只收待回火的件，一次一件；炉子烧着时由方块实体计时。
        this.addSlot(new Slot(container, BrickFurnaceBlockEntity.SLOT_TEMPER, TEMPER_SLOT_X, SLOT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return BrickFurnaceBlockEntity.isTemperable(stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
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

        if (index < 3) {
            // 炉子里的三格 -> 背包
            if (!this.moveItemStackTo(stack, 3, 39, true)) {
                return ItemStack.EMPTY;
            }
        } else if (StockHeat.isHeatable(stack)
                && this.moveItemStackTo(stack, SLOT_STOCK, SLOT_STOCK + 1, false)) {
            // 背包里的料 -> 料格
        } else if (BrickFurnaceBlockEntity.isFuel(stack)
                && this.moveItemStackTo(stack, SLOT_FUEL, SLOT_FUEL + 1, false)) {
            // 背包里的燃料 -> 燃料格
        } else if (BrickFurnaceBlockEntity.isTemperable(stack)
                && this.moveItemStackTo(stack, SLOT_TEMPER, SLOT_TEMPER + 1, false)) {
            // 背包里的待回火件 -> 回火格
        } else if (index < 30) {
            if (!this.moveItemStackTo(stack, 30, 39, false)) {
                return ItemStack.EMPTY;
            }
        } else if (!this.moveItemStackTo(stack, 3, 30, false)) {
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

    /** 回火计到哪了，0–200；屏幕画进度条用。 */
    public int getTemperTicks() {
        return data.get(BrickFurnaceBlockEntity.DATA_TEMPER_TICKS);
    }

    /** 回火格那件是不是已经回完、等着取。 */
    public boolean isTemperDone() {
        return BrickFurnaceBlockEntity.isTempered(this.getSlot(SLOT_TEMPER).getItem());
    }

    public ItemStack getFuelStack() {
        return this.getSlot(SLOT_FUEL).getItem();
    }

    /** 炉膛里那件料；界面与悬停都按它算火候。 */
    public ItemStack getStockStack() {
        return this.getSlot(SLOT_STOCK).getItem();
    }
}
