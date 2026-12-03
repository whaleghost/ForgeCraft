package com.forgecraft.block;

import com.forgecraft.forging.BellowsTier;
import com.forgecraft.menu.BrickFurnaceMenu;
import com.forgecraft.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.function.Predicate;

/**
 * 砖炉的炉膛：温度、燃料与状态都在这里。
 *
 * <p>燃料不按原版熔炉的配方走，只认“烧得着”这一条：炉里最多存一摞同种燃料，
 * 正烧的那一根留在槽里不扣，烧完才扣一根。温度按 tick 往燃料底温上爬，
 * 火灭了就往环境温度回落；界面读的 {@link ContainerData} 全是这几个数的投影。
 *
 * <p>鼓风：{@link #blow} 只续“还在鼓”的计时，风压按 tick 涨落；
 * 目标温度 = 燃料底温 + {@link #bellowsBoost}，封顶在这一档风箱的天花板。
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

    /** 按住右键时每次交互把“还在鼓”续这么多 tick；客户端每 4 tick 重发一次，留一倍余量。 */
    private static final int BELLOWS_HOLD_TICKS = 8;
    /** 鼓风时每 tick 往上顶多少：满风 100 度要 50 tick（2.5 秒）。 */
    private static final int BELLOWS_RISE_PER_TICK = 2;
    /** 松手后每 tick 回落多少：100 度约 13 tick 落光。 */
    private static final int BELLOWS_FALL_PER_TICK = 8;
    /** 鼓声与火星的间隔：别跟着 4 tick 的交互包连珠。 */
    private static final int BELLOWS_PUFF_INTERVAL = 10;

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

    /** 一条燃料底温规则：匹配什么、给多少度。 */
    private record FuelHeatRule(Predicate<ItemStack> matches, int heat) { }

    /** 燃烧时间分档：按上限从小到大排，烧得越久底温越高；最后一档兜住所有长烧料。 */
    private record BurnTimeBand(int maxBurnTime, int heat) { }

    /** 单列的燃料；按顺序匹配，第一个命中的算数——单项优先于标签。 */
    private static final List<FuelHeatRule> FUEL_HEAT_RULES = List.of(
            new FuelHeatRule(stack -> stack.is(Items.COAL_BLOCK), 1000),
            new FuelHeatRule(stack -> stack.is(ItemTags.COALS), 900),
            new FuelHeatRule(stack -> stack.is(Items.BLAZE_ROD), 1100),
            new FuelHeatRule(stack -> stack.is(Items.DRIED_KELP_BLOCK), 700),
            new FuelHeatRule(stack -> stack.is(ItemTags.LOGS_THAT_BURN), 700),
            new FuelHeatRule(stack -> stack.is(ItemTags.PLANKS), 650),
            new FuelHeatRule(stack -> stack.is(Items.STICK), 550));

    private static final List<BurnTimeBand> BURN_TIME_BANDS = List.of(
            new BurnTimeBand(100, 450),
            new BurnTimeBand(300, 550),
            new BurnTimeBand(800, 650),
            new BurnTimeBand(1600, 800),
            new BurnTimeBand(4000, 900),
            new BurnTimeBand(Integer.MAX_VALUE, 1000));

    private ItemStack fuel = ItemStack.EMPTY;
    private int temperature = AMBIENT_TEMPERATURE;
    private boolean lit;
    private int burnTime;
    private int burnTimeTotal;
    /** 正烧那一根的底温；没点火时用 {@link #fuelHeat(ItemStack)} 现算。 */
    private int currentFuelHeat;
    /** 风箱加成：当前高出燃料底温的那一段，随鼓风涨落。 */
    private int bellowsBoost;
    /** 这一股风还剩多少 tick；每次鼓风交互续到 {@link #BELLOWS_HOLD_TICKS}。 */
    private int bellowsTicks;
    /** 当前这一档风箱的满风；没有鼓风时归零。 */
    private int bellowsMaxBoost;
    /** 当前这一档风箱的天花板；燃料底温已经高过它时以底温为准。 */
    private int bellowsMaxTemperature;
    /** 上一次鼓声/火星的 gameTime；{@code -1} 表示还没响过。 */
    private long lastPuffTick = -1;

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
                furnace.tickBellows();
                furnace.temperature = approach(furnace.temperature, furnace.targetTemperature(), HEAT_PER_TICK);
                if (furnace.burnTime <= 0) {
                    furnace.finishCurrentFuel();
                }
                changed = true;
            }
        }
        if (!furnace.lit) {
            // 火灭了，风也停：别把上一炉的加成带进下一炉。
            furnace.resetBellows();
            if (furnace.temperature != AMBIENT_TEMPERATURE) {
                furnace.temperature = approach(furnace.temperature, AMBIENT_TEMPERATURE, COOL_PER_TICK);
                changed = true;
            }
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

    /**
     * 鼓一下：风箱贴邻且炉子正烧着才有效。
     *
     * <p>每次交互只把“还在鼓”的计时续上；升压放在 {@link #tick} 里按 tick 走，
     * 这样客户端包的快慢不影响手感。声音与火星每 {@link #BELLOWS_PUFF_INTERVAL} tick 一次，
     * 免得跟着 4 tick 的交互包连珠。
     *
     * @return 风有没有进去；炉子没点火时为 {@code false}。
     */
    public boolean blow(BlockPos drumPos, Direction mouthDirection, BellowsTier tier) {
        if (!lit) {
            return false;
        }
        bellowsMaxBoost = Math.max(bellowsMaxBoost, tier.maxBoost());
        bellowsMaxTemperature = Math.max(bellowsMaxTemperature, tier.maxTemperature());
        bellowsTicks = BELLOWS_HOLD_TICKS;
        puff(drumPos, mouthDirection);
        return true;
    }

    /** 按住时续风、松手后回落；火灭了由 {@link #tick} 直接清零。 */
    private void tickBellows() {
        if (bellowsTicks > 0) {
            bellowsTicks--;
            if (bellowsBoost < bellowsMaxBoost) {
                bellowsBoost = Math.min(bellowsMaxBoost, bellowsBoost + BELLOWS_RISE_PER_TICK);
            }
        } else if (bellowsBoost > 0) {
            bellowsBoost = Math.max(0, bellowsBoost - BELLOWS_FALL_PER_TICK);
            if (bellowsBoost == 0) {
                bellowsMaxBoost = 0;
                bellowsMaxTemperature = 0;
            }
        }
    }

    /** 火灭了：风也停，别把上一炉的加成带进下一炉。 */
    private void resetBellows() {
        bellowsBoost = 0;
        bellowsTicks = 0;
        bellowsMaxBoost = 0;
        bellowsMaxTemperature = 0;
        // 下一炉点着后的第一口风要出声，不沿用上一炉的鼓声间隔。
        lastPuffTick = -1;
    }

    /**
     * 这一炉此刻能到的温度：燃料底温 + 风，封顶在这一档风箱的天花板。
     *
     * <p>燃料底温本来就高过天花板时，按底温算——风再大也不会把火吹凉。
     */
    private int targetTemperature() {
        int target = currentFuelHeat + bellowsBoost;
        if (bellowsBoost > 0 && bellowsMaxTemperature > 0) {
            target = Math.min(target, bellowsMaxTemperature);
        }
        return Math.max(currentFuelHeat, target);
    }

    /**
     * 鼓嘴的一团气与炉窗的火星，配一记闷闷的鼓声。
     *
     * <p>坐标按方块边界算：木嘴端面压在鼓与炉的公共面上，风从那里进去；
     * 炉窗在炉壁 y 3–6，取中线 4.5/16。只在服务端发，客户端收包。
     */
    private void puff(BlockPos drumPos, Direction mouthDirection) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        long now = serverLevel.getGameTime();
        if (lastPuffTick >= 0 && now - lastPuffTick < BELLOWS_PUFF_INTERVAL) {
            return;
        }
        lastPuffTick = now;

        double dirX = mouthDirection.getStepX();
        double dirZ = mouthDirection.getStepZ();

        // 鼓嘴：一团气，刚吐进炉窗里（0.52 越过公共面，别被木嘴挡住）。
        double mouthX = drumPos.getX() + 0.5 + dirX * 0.52;
        double mouthZ = drumPos.getZ() + 0.5 + dirZ * 0.52;
        serverLevel.sendParticles(ParticleTypes.CLOUD,
                mouthX, drumPos.getY() + 0.27, mouthZ,
                2, 0.06, 0.03, 0.06, 0.01);

        // 炉窗：被风顶起来的火星与一股烟。窗口在 y 3–6，中线 4.5/16。
        double windowX = worldPosition.getX() + 0.5 - dirX * 0.45;
        double windowZ = worldPosition.getZ() + 0.5 - dirZ * 0.45;
        double windowY = worldPosition.getY() + 4.5 / 16.0;
        serverLevel.sendParticles(ParticleTypes.FLAME, windowX, windowY, windowZ,
                2, 0.1, 0.06, 0.1, 0.01);
        serverLevel.sendParticles(ParticleTypes.SMOKE, windowX, windowY, windowZ,
                1, 0.08, 0.08, 0.08, 0.005);

        serverLevel.playSound(null, drumPos, SoundEvents.WOOL_HIT, SoundSource.BLOCKS, 0.55F, 0.6F);
        serverLevel.playSound(null, worldPosition, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS, 0.35F, 1.3F);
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
     * 燃料的底温。先查单列的燃料表，再按燃烧时间分档兜底；
     * 数字先按燃料种类分档，等炉温那一轮实测再调。
     */
    public static int fuelHeat(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        for (FuelHeatRule rule : FUEL_HEAT_RULES) {
            if (rule.matches().test(stack)) {
                return rule.heat();
            }
        }
        return burnTimeHeat(stack.getBurnTime(RecipeType.SMELTING));
    }

    /**
     * 原版能烧但没单列的（树苗、海带之类）按燃烧时间兜底。
     * 最后一档是 {@link Integer#MAX_VALUE}，正常燃烧时间一定落在里面。
     */
    private static int burnTimeHeat(int burnTime) {
        for (BurnTimeBand band : BURN_TIME_BANDS) {
            if (burnTime <= band.maxBurnTime()) {
                return band.heat();
            }
        }
        return BURN_TIME_BANDS.getLast().heat();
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
            case DATA_TARGET_TEMPERATURE -> lit ? targetTemperature() : 0;
            default -> 0;
        };
    }

    /** 界面只读“底温”——风助只进目标温度，不混进燃料读数。 */
    private int getDisplayFuelHeat() {
        if (lit && currentFuelHeat > 0) {
            return currentFuelHeat;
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
    @NotNull
    public Component getDisplayName() {
        return Component.translatable("container.forgecraft.brick_furnace");
    }

    @Override
    public AbstractContainerMenu createMenu(
            int containerId, @NotNull Inventory playerInventory, @NotNull Player player
    ) {
        return new BrickFurnaceMenu(containerId, playerInventory, this);
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Temperature", temperature);
        tag.putBoolean("Lit", lit);
        tag.putInt("BurnTime", burnTime);
        tag.putInt("BurnTimeTotal", burnTimeTotal);
        tag.putInt("FuelHeat", currentFuelHeat);
        // 风压是“这一刻有人在鼓”的读数，不存档：读档时不该带着上一股风。
        if (!fuel.isEmpty()) {
            tag.put("Fuel", fuel.save(registries));
        }
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        temperature = Math.clamp(tag.getInt("Temperature"), 0, MAX_TEMPERATURE);
        lit = tag.getBoolean("Lit");
        burnTime = Math.max(0, tag.getInt("BurnTime"));
        burnTimeTotal = Math.max(0, tag.getInt("BurnTimeTotal"));
        currentFuelHeat = Math.max(0, tag.getInt("FuelHeat"));
        resetBellows();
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
    @NotNull
    public ItemStack getItem(int slot) {
        return slot == 0 ? fuel : ItemStack.EMPTY;
    }

    @Override
    @NotNull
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
    @NotNull
    public ItemStack removeItemNoUpdate(int slot) {
        if (slot != 0) {
            return ItemStack.EMPTY;
        }
        ItemStack removed = fuel;
        fuel = ItemStack.EMPTY;
        return removed;
    }

    @Override
    public void setItem(int slot, @NotNull ItemStack stack) {
        if (slot != 0) {
            return;
        }
        fuel = stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
        setChanged();
        updateBlockState();
    }

    @Override
    public boolean canPlaceItem(int slot, @NotNull ItemStack stack) {
        return slot == 0 && isFuel(stack);
    }

    @Override
    public void clearContent() {
        fuel = ItemStack.EMPTY;
        setChanged();
        updateBlockState();
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

}
