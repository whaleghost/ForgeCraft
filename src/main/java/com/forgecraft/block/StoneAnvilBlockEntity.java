package com.forgecraft.block;

import com.forgecraft.forging.ForgeType;
import com.forgecraft.menu.AnvilMenu;
import com.forgecraft.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * 砧的方块实体：一个放料/件的格子，加一个“打什么件”的选择。
 *
 * <p>砧只记这两样。温度、回炉次数、成色都在件自己身上（docs/锻打与强化.md §3.0），
 * 砧不替件记账——所以这里没有 tick，也没有会随时间变的东西。
 *
 * <p>甲片是唯一要锻砧的件，石砧上选不中；判定在 {@link ForgeType#isAllowedOn(int)}。
 */
public class StoneAnvilBlockEntity extends BlockEntity implements MenuProvider, Container {
    /** 砧的档位：石砧。锻砧接进来时另起一档。 */
    public static final int TIER_STONE = 0;
    public static final int TIER_FORGE = 1;

    /** 唯一一格：料或件。 */
    public static final int SLOT_INPUT = 0;

    /** 界面同步字段：当前选中的件（下标，-1 是没选）与砧的档位。 */
    public static final int DATA_TYPE = 0;
    public static final int DATA_TIER = 1;
    public static final int DATA_COUNT = 2;

    /** 没选件。 */
    public static final int NO_TYPE = -1;

    private static final String TAG_INPUT = "Input";
    private static final String TAG_TYPE = "ForgeType";

    private ItemStack input = ItemStack.EMPTY;
    private int selectedType = NO_TYPE;

    public StoneAnvilBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STONE_ANVIL.get(), pos, state);
    }

    /** 砧的档位；石砧恒为 0。 */
    public int getTier() {
        return TIER_STONE;
    }

    /** 当前选中的件；没选给 {@code null}。 */
    @Nullable
    public ForgeType getSelectedType() {
        return ForgeType.byIndex(selectedType);
    }

    public int getSelectedTypeIndex() {
        return selectedType;
    }

    /**
     * 换一件打。脏下标、越界、砧不够档一律拒绝——客户端的按钮包不可信。
     *
     * @return 换成了没有；没换成时界面不该给点击音效。
     */
    public boolean selectType(int index) {
        ForgeType type = ForgeType.byIndex(index);
        if (type == null || !type.isAllowedOn(getTier())) {
            return false;
        }
        if (selectedType != index) {
            selectedType = index;
            setChanged();
        }
        return true;
    }

    /** 界面用的只读数据；下标见 DATA_*。 */
    public ContainerData createData() {
        return new ContainerData() {
            @Override
            public int get(int index) {
                return switch (index) {
                    case DATA_TYPE -> selectedType;
                    case DATA_TIER -> getTier();
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {
                // 只读：界面按钮走 clickMenuButton，不走这条路。
            }

            @Override
            public int getCount() {
                return DATA_COUNT;
            }
        };
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.forgecraft.anvil");
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new AnvilMenu(containerId, playerInventory, this);
    }

    // ---- 容器 ----

    @Override
    public int getContainerSize() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return input.isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return input;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack taken = input.split(amount);
        if (!taken.isEmpty()) {
            setChanged();
        }
        return taken;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack taken = input;
        input = ItemStack.EMPTY;
        return taken;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        input = stack;
        if (input.getCount() > getMaxStackSize()) {
            input.setCount(getMaxStackSize());
        }
        setChanged();
    }

    /** 一次只放一件：砧上是“这一件”，不是一摞。 */
    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public void clearContent() {
        input = ItemStack.EMPTY;
    }

    // ---- 存档 ----

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(TAG_TYPE, selectedType);
        if (!input.isEmpty()) {
            tag.put(TAG_INPUT, input.save(registries));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        int saved = tag.getInt(TAG_TYPE);
        // 存档可能是旧档或坏档：越界就当没选。
        selectedType = ForgeType.byIndex(saved) != null ? saved : NO_TYPE;
        input = tag.contains(TAG_INPUT)
                ? ItemStack.parseOptional(registries, tag.getCompound(TAG_INPUT))
                : ItemStack.EMPTY;
    }
}
