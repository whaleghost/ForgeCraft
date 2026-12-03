package com.forgecraft.menu;

import com.forgecraft.block.StoneAnvilBlockEntity;
import com.forgecraft.forging.ForgeType;
import com.forgecraft.item.ForgePartItem;
import com.forgecraft.registry.ModItemTags;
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
import org.jetbrains.annotations.Nullable;

/**
 * 砧的界面：一排“打什么件”的按钮，加一个放料/件的格子。
 *
 * <p>按钮走 {@link #clickMenuButton}——客户端只发一个下标，换不换得成由服务端那格说了算，
 * 所以石砧上点甲片不会有反应，也不会有点击音效。
 *
 * <p>布局常量都在这儿，屏幕照着画，两边不会各写一套坐标。
 */
public class AnvilMenu extends AbstractContainerMenu {
    /** 料/件格。 */
    public static final int SLOT_X = 80;
    public static final int SLOT_Y = 52;

    /** 背包区，和砖炉同一套位置。 */
    public static final int INVENTORY_X = 8;
    public static final int INVENTORY_ROW_Y = 96;
    public static final int HOTBAR_Y = 156;
    public static final int INVENTORY_LABEL_Y = 84;

    /** 类型按钮那一排：七个 18×18，间隔 2，位置与贴图里的凹槽一一对应。 */
    public static final int TYPE_ROW_X = 19;
    public static final int TYPE_ROW_Y = 26;
    public static final int TYPE_BUTTON_SIZE = 18;
    public static final int TYPE_BUTTON_GAP = 2;

    private final ContainerData data;
    private final ContainerLevelAccess access;
    /** 服务端才有；客户端那份拿不到方块实体。 */
    @Nullable
    private final StoneAnvilBlockEntity anvil;

    /** 服务端：格子和读数直接挂在砧上。 */
    public AnvilMenu(int containerId, Inventory playerInventory, StoneAnvilBlockEntity anvil) {
        this(containerId, playerInventory, anvil.getBlockPos(), anvil, anvil.createData(), anvil);
    }

    /** 客户端：格子内容与读数由原版同步包填充。 */
    public AnvilMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf buf) {
        this(containerId, playerInventory, buf.readBlockPos(),
                new SimpleContainer(1) {
                    @Override
                    public int getMaxStackSize() {
                        return 1;
                    }
                },
                new SimpleContainerData(StoneAnvilBlockEntity.DATA_COUNT),
                null);
    }

    private AnvilMenu(int containerId, Inventory playerInventory, BlockPos pos,
                      Container input, ContainerData data, @Nullable StoneAnvilBlockEntity anvil) {
        super(ModMenus.ANVIL.get(), containerId);
        this.data = data;
        this.anvil = anvil;
        this.access = ContainerLevelAccess.create(playerInventory.player.level(), pos);

        // 料/件格：只收件（七个件型）与料（#forgecraft:forge_stock）。
        // 砧只认这两类；别的物品放不进来，省得把工具、方块当料打。
        this.addSlot(new Slot(input, StoneAnvilBlockEntity.SLOT_INPUT, SLOT_X, SLOT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof ForgePartItem || stack.is(ModItemTags.FORGE_STOCK);
            }
        });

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

    /**
     * 点了一个类型按钮。脏下标、越界、砧不够档都在方块实体那边挡掉。
     *
     * @return 换成了没有；没换成，客户端别放点击音效。
     */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        return this.anvil != null && this.anvil.selectType(id);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }

        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();

        if (index == StoneAnvilBlockEntity.SLOT_INPUT) {
            if (!this.moveItemStackTo(stack, 1, 37, true)) {
                return ItemStack.EMPTY;
            }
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
        return this.access.evaluate((level, pos) -> level.getBlockEntity(pos) instanceof StoneAnvilBlockEntity
                && player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) <= 64.0D, false);
    }

    public int getSelectedTypeIndex() {
        return data.get(StoneAnvilBlockEntity.DATA_TYPE);
    }

    public int getTier() {
        return data.get(StoneAnvilBlockEntity.DATA_TIER);
    }

    /** 这一档砧出不出得了这一件；界面据此决定按钮是亮的还是灰的。 */
    public boolean isTypeSelectable(int index) {
        ForgeType type = ForgeType.byIndex(index);
        return type != null && type.isAllowedOn(getTier());
    }
}
