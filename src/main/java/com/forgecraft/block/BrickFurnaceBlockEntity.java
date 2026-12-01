package com.forgecraft.block;

import com.forgecraft.menu.BrickFurnaceMenu;
import com.forgecraft.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 砖炉的炉膛：温度、燃料与状态都在这里。
 *
 * <p>燃料不按原版熔炉的配方走，只认“烧得着”这一条：炉里最多存一摞同种燃料，
 * 正烧的那一根留在槽里不扣，烧完才扣一根。温度按 tick 往燃料底温上爬，
 * 火灭了就往环境温度回落；界面读的 {@link ContainerData} 全是这几个数的投影。
 *
 * <p>鼓风还没接：{@link #bellowsBoost} 先留 0，等风箱那一轮往这里加。
 */
public class BrickFurnaceBlockEntity extends BlockEntity implements MenuProvider, Container {
    /** 炉子冷透时的温度，也是回落的终点。 */
    public static final int AMBIENT_TEMPERATURE = 20;
    /** 界面温度尺的上限；砖炉本身耐温约 1500，尺子留一截给将来的强鼓风。 */
    public static final int MAX_TEMPERATURE = 1700;
    /** 没火但还高于这个温度，显示“余温”。 */
    public static final int COOLING_THRESHOLD = 120;

    /** 每个 tick 升温多少；900 度约 15 秒到。 */
    private static final int HEAT_PER_TICK = 3;
    /** 每个 tick 降温多少；从 900 度冷回环境约 45 秒。 */
    private static final int COOL_PER_TICK = 1;

    /** 界面同步的字段下标，顺序改了要一起改 {@link BrickFurnaceMenu} 与屏幕。 */
    public static final int DATA_TEMPERATURE = 0;
    public static final int DATA_FUEL_HEAT = 1;
    public static final int DATA_BURN_TIME = 2;
    public static final int DATA_BURN_TIME_TOTAL = 3;
    public static final int DATA_LIT = 4;
    public static final int DATA_STATUS = 5;
    public static final int DATA_FUEL_COUNT = 6;
    public static final int DATA_TARGET_TEMPERATURE = 7;
    public static final int DATA_COUNT = 8;

    /** 状态读数；界面按这个下标取词条。 */
    public static final int STATUS_EMPTY = 0;
    public static final int STATUS_FUELED = 1;
    public static final int STATUS_LIT = 2;
    public static final int STATUS_COOLING = 3;

    private ItemStack fuel = ItemStack.EMPTY;
    private int temperature = AMBIENT_TEMPERATURE;
    private boolean lit;
    private int burnTime;
    private int burnTimeTotal;
    /** 正烧那一根的底温；没点火时用 {@link #fuelHeat(ItemStack)} 现算。 */
    private int currentFuelHeat;
    /** 风箱加成，先留 0。 */
    private int bellowsBoost;

    public BrickFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BRICK_FURNACE.get(), pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, BrickFurnaceBlockEntity furnace) {
        if (level.isClientSide) {
            return;
        }

        boolean changed = false;
        if (furnace.lit) {
            if (furnace.burnTime <= 0 && !furnace.startNextFuel()) {
                furnace.lit = false;
            }
            if (furnace.lit) {
                furnace.burnTime--;
                furnace.temperature = approach(furnace.temperature, furnace.currentFuelHeat + furnace.bellowsBoost, HEAT_PER_TICK);
                if (furnace.burnTime <= 0) {
                    furnace.finishCurrentFuel();
                }
                changed = true;
            }
        }
        if (!furnace.lit && furnace.temperature != AMBIENT_TEMPERATURE) {
            furnace.temperature = approach(furnace.temperature, AMBIENT_TEMPERATURE, COOL_PER_TICK);
            changed = true;
        }

        // 每 tick 校一次方块态；只有真的换了才 setBlock。
        furnace.updateBlockState();
        if (changed) {
            furnace.setChanged();
        }
    }

    private static int approach(int current, int target, int step) {
        if (current < target) {
            return Math.min(target, current + step);
        }
        if (current > target) {
            return Math.max(target, current - step);
        }
        return current;
    }

    /** 点着：燃料格里要有料；已经烧着就返回 false。 */
    public boolean ignite() {
        if (lit || fuel.isEmpty()) {
            return false;
        }
        if (!startNextFuel()) {
            return false;
        }
        lit = true;
        setChanged();
        updateBlockState();
        return true;
    }

    /**
     * 点着一根燃料。预付：先把这一根从燃料格扣掉，再按它的燃烧时间计时，
     * 和原版熔炉一致；格子里剩下的是下一根。
     */
    private boolean startNextFuel() {
        if (fuel.isEmpty()) {
            return false;
        }
        ItemStack one = fuel.copyWithCount(1);
        int burn = one.getBurnTime(RecipeType.SMELTING);
        if (burn <= 0) {
            fuel = ItemStack.EMPTY;
            return false;
        }
        currentFuelHeat = fuelHeat(one);
        burnTime = burn;
        burnTimeTotal = burn;
        fuel.shrink(1);
        if (fuel.isEmpty()) {
            fuel = ItemStack.EMPTY;
        }
        return true;
    }

    /** 这一根烧完了：从格子里预付下一根；没有就灭火。 */
    private void finishCurrentFuel() {
        burnTime = 0;
        burnTimeTotal = 0;
        if (!startNextFuel()) {
            lit = false;
        }
    }

    /** 燃料只认“能烧”且不是岩浆桶（桶不能凭空消失）。 */
    public static boolean isFuel(ItemStack stack) {
        return !stack.isEmpty()
                && !stack.is(Items.LAVA_BUCKET)
                && stack.getBurnTime(RecipeType.SMELTING) > 0;
    }

    /**
     * 燃料的底温。数字先按燃料种类分档，等炉温那一轮实测再调；
     * 原版能烧但这里没单列的（树苗、海带之类）按燃烧时间兜底。
     */
    public static int fuelHeat(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        if (stack.is(Items.COAL_BLOCK)) {
            return 1000;
        }
        if (stack.is(ItemTags.COALS)) {
            return 900;
        }
        if (stack.is(Items.BLAZE_ROD)) {
            return 1100;
        }
        if (stack.is(Items.DRIED_KELP_BLOCK)) {
            return 700;
        }
        if (stack.is(ItemTags.LOGS_THAT_BURN)) {
            return 700;
        }
        if (stack.is(ItemTags.PLANKS)) {
            return 650;
        }
        if (stack.is(Items.STICK)) {
            return 550;
        }
        int burn = stack.getBurnTime(RecipeType.SMELTING);
        if (burn <= 100) {
            return 450;
        }
        if (burn <= 300) {
            return 550;
        }
        if (burn <= 800) {
            return 650;
        }
        if (burn <= 1600) {
            return 800;
        }
        if (burn <= 4000) {
            return 900;
        }
        return 1000;
    }

    private void updateBlockState() {
        if (level == null || level.isClientSide) {
            return;
        }
        BrickFurnaceBlock.State target = lit
                ? BrickFurnaceBlock.State.LIT
                : (fuel.isEmpty() ? BrickFurnaceBlock.State.EMPTY : BrickFurnaceBlock.State.FUELED);
        BlockState state = getBlockState();
        if (state.getValue(BrickFurnaceBlock.STATE) != target) {
            level.setBlock(worldPosition, state.setValue(BrickFurnaceBlock.STATE, target), 3);
        }
    }

    /** 界面用的只读数据；字段下标见 DATA_*。 */
    public ContainerData createData() {
        return new ContainerData() {
            @Override
            public int get(int index) {
                return BrickFurnaceBlockEntity.this.getData(index);
            }

            @Override
            public void set(int index, int value) {
                // 只读：客户端收到的值由 SimpleContainerData 存，不需要回写炉子。
            }

            @Override
            public int getCount() {
                return DATA_COUNT;
            }
        };
    }

    private int getData(int index) {
        return switch (index) {
            case DATA_TEMPERATURE -> temperature;
            case DATA_FUEL_HEAT -> getDisplayFuelHeat();
            case DATA_BURN_TIME -> lit ? burnTime : 0;
            case DATA_BURN_TIME_TOTAL -> getDisplayBurnTimeTotal();
            case DATA_LIT -> lit ? 1 : 0;
            case DATA_STATUS -> getStatus();
            case DATA_FUEL_COUNT -> fuel.getCount();
            case DATA_TARGET_TEMPERATURE -> lit ? currentFuelHeat + bellowsBoost : 0;
            default -> 0;
        };
    }

    private int getDisplayFuelHeat() {
        if (lit && currentFuelHeat > 0) {
            return currentFuelHeat + bellowsBoost;
        }
        return fuel.isEmpty() ? 0 : fuelHeat(fuel);
    }

    private int getDisplayBurnTimeTotal() {
        if (lit && burnTimeTotal > 0) {
            return burnTimeTotal;
        }
        return fuel.isEmpty() ? 0 : fuel.getBurnTime(RecipeType.SMELTING);
    }

    public int getStatus() {
        if (lit) {
            return STATUS_LIT;
        }
        if (!fuel.isEmpty()) {
            return STATUS_FUELED;
        }
        return temperature > COOLING_THRESHOLD ? STATUS_COOLING : STATUS_EMPTY;
    }

    public int getTemperature() {
        return temperature;
    }

    public boolean isLit() {
        return lit;
    }

    public ItemStack getFuelStack() {
        return fuel;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.forgecraft.brick_furnace");
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new BrickFurnaceMenu(containerId, playerInventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Temperature", temperature);
        tag.putBoolean("Lit", lit);
        tag.putInt("BurnTime", burnTime);
        tag.putInt("BurnTimeTotal", burnTimeTotal);
        tag.putInt("FuelHeat", currentFuelHeat);
        tag.putInt("BellowsBoost", bellowsBoost);
        if (!fuel.isEmpty()) {
            tag.put("Fuel", fuel.save(registries));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        temperature = Math.max(0, Math.min(MAX_TEMPERATURE, tag.getInt("Temperature")));
        lit = tag.getBoolean("Lit");
        burnTime = Math.max(0, tag.getInt("BurnTime"));
        burnTimeTotal = Math.max(0, tag.getInt("BurnTimeTotal"));
        currentFuelHeat = Math.max(0, tag.getInt("FuelHeat"));
        bellowsBoost = Math.max(0, tag.getInt("BellowsBoost"));
        fuel = tag.contains("Fuel") ? ItemStack.parseOptional(registries, tag.getCompound("Fuel")) : ItemStack.EMPTY;

        // 预付制下“烧着但格子里没料”是正常的（最后一根）；只清理没有燃烧时间的坏状态。
        if (lit && burnTime <= 0) {
            lit = false;
        }
        if (lit && currentFuelHeat <= 0) {
            currentFuelHeat = fuel.isEmpty() ? 600 : fuelHeat(fuel);
        }
        if (burnTimeTotal < burnTime) {
            burnTimeTotal = burnTime;
        }
    }

    @Override
    public int getContainerSize() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return fuel.isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot == 0 ? fuel : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        if (slot != 0 || amount <= 0 || fuel.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack removed = fuel.split(amount);
        if (!removed.isEmpty()) {
            setChanged();
            updateBlockState();
        }
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        if (slot != 0) {
            return ItemStack.EMPTY;
        }
        ItemStack removed = fuel;
        fuel = ItemStack.EMPTY;
        return removed;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot != 0) {
            return;
        }
        fuel = stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
        setChanged();
        updateBlockState();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == 0 && isFuel(stack);
    }

    @Override
    public void clearContent() {
        fuel = ItemStack.EMPTY;
        setChanged();
        updateBlockState();
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }
}
