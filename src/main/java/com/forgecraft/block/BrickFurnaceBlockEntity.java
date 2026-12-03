package com.forgecraft.block;

import com.forgecraft.forging.BellowsTier;
import com.forgecraft.forging.ForgeMaterial;
import com.forgecraft.forging.ForgePartData;
import com.forgecraft.forging.PartState;
import com.forgecraft.forging.StockHeat;
import com.forgecraft.item.ForgePartItem;
import com.forgecraft.menu.BrickFurnaceMenu;
import com.forgecraft.registry.ModBlockEntities;
import com.forgecraft.registry.ModComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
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
import net.minecraft.world.level.block.Block;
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
 *
 * <p>炉膛里还烧着一件料：烧着时按 tick 往炉温上靠，火灭了就按料自己的冷却速度回落。
 * 料的温度不记在炉子里——它跟着料走（{@link StockHeat}），炉子只管这一炉有多热。
 *
 * <p>第三格是回火格：只收待回火的件，炉子烧着时计 {@link #TEMPER_TICKS} tick（10 秒），
 * 火灭暂停、续火接着走。件在炉沿上画出来（{@code BrickFurnaceRenderer}），
 * 格子里那件是真正的存储——表现归表现，账还在炉门里。
 */
public class BrickFurnaceBlockEntity extends BlockEntity implements MenuProvider, Container {

    /** 炉子冷透时的温度，也是回落的终点。 */
    public static final int AMBIENT_TEMPERATURE = 20;
    /** 界面温度尺的上限；砖炉本身耐温约 1500，尺子留一截给将来的强鼓风。 */
    public static final int MAX_TEMPERATURE = 1700;
    /** 没火但还高于这个温度，显示“余温”。 */
    public static final int COOLING_THRESHOLD = 120;

    /** 炉膛里的三格：0 燃料、1 料、2 回火。界面坐标见 {@code BrickFurnaceMenu}。 */
    public static final int SLOT_FUEL = 0;
    public static final int SLOT_STOCK = 1;
    public static final int SLOT_TEMPER = 2;

    /** 回火要 10 秒（200 tick）；只在炉子烧着时走，火灭暂停。 */
    public static final int TEMPER_TICKS = 200;

    /** 料在炉里每 tick 往炉温上靠多少：炉温够时 20 到 900 约 11 秒。 */
    private static final float STOCK_HEAT_PER_TICK = 4.0F;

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
    public static final int DATA_TEMPER_TICKS = 8;
    public static final int DATA_COUNT = 9;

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
    /** 炉膛里的料；界面一次放一件，别的容器（漏斗之类）塞进来时整摞照收，不丢件。 */
    private ItemStack stock = ItemStack.EMPTY;
    /** 回火格：只收待回火的件；火着时往 {@link #TEMPER_TICKS} 数。 */
    private ItemStack tempering = ItemStack.EMPTY;
    private int temperTicks;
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

        // 料跟着这一炉的温度走；火灭了就让它自己凉。
        changed |= furnace.tickStock();

        // 回火只看火着没着，不看炉温：炉边余温，火灭暂停。
        changed |= furnace.tickTempering();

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
     * 炉膛里的料：烧着时朝炉温靠；火灭了就按料自己的冷却速度往下掉。
     *
     * <p>不另给料排一个 tick 队列：温度与测量时刻一直在组件里，凉到常温由这里或
     * {@code StockHeatEvents} 把组件摘掉。烧着时每 tick 都改写测量时刻，料就不会
     * 在火里按“出炉冷却”掉温。
     *
     * @return 这一 tick 料有没有变；变了要 setChanged。
     */
    private boolean tickStock() {
        if (stock.isEmpty() || level == null) {
            return false;
        }
        ForgeMaterial material = StockHeat.materialOf(stock);
        if (material == null) {
            return false;
        }

        long now = level.getGameTime();
        float current = StockHeat.temperatureOf(stock, now);
        if (lit) {
            float target = Math.min((float) temperature, (float) ForgePartData.MAX_TEMPERATURE);
            // 往炉温上靠：比炉温低就快烧，比炉温高就按料自己的冷却速度退，不猛冷。
            float next = current < target
                    ? Math.min(target, current + STOCK_HEAT_PER_TICK)
                    : Math.max(target, current - material.coolingPerSecond() / 20.0F);
            StockHeat.set(stock, next, now);
            return true;
        }

        // 火灭了：料在炉膛里自然凉；凉到常温就把组件摘掉，好和冷锭叠。
        if (StockHeat.of(stock) != null && current <= ForgePartData.AMBIENT + 0.01F) {
            StockHeat.clear(stock);
            return true;
        }
        return false;
    }

    /**
     * 回火格：炉子烧着才走，火灭暂停；走满 {@link #TEMPER_TICKS} 就把件态推到成品件。
     *
     * <p>只看火，不看炉温——回火不分料，也不看这一炉烧到多少度
     * （docs/锻打与强化.md §3.4）。
     *
     * @return 这一 tick 回火格有没有变；变了要 setChanged。
     */
    private boolean tickTempering() {
        if (tempering.isEmpty() || !isTempering()) {
            return false;
        }
        if (!lit) {
            return false;
        }
        if (temperTicks < TEMPER_TICKS) {
            temperTicks++;
        }
        if (temperTicks >= TEMPER_TICKS) {
            finishTempering();
        }
        return true;
    }

    /** 回火格里的件还在“待回火”那一步。 */
    private boolean isTempering() {
        return tempering.getItem() instanceof ForgePartItem
                && ForgePartItem.dataOf(tempering).state() == PartState.TO_TEMPER;
    }

    /**
     * 回火完了：件态转成品件、温度回常温。
     *
     * <p>只改件态；淬火失败、过烧这些缺陷原样留着——“回火是预防，不是补救”。
     * 抽签（docs/强化.md §2）接进来时，落点就在这里。
     */
    private void finishTempering() {
        if (tempering.isEmpty() || !isTempering()) {
            return;
        }
        ForgePartData data = ForgePartItem.dataOf(tempering);
        ItemStack done = tempering.copy();
        done.set(ModComponents.FORGE_PART.get(), data.tempered());
        tempering = done;
        temperTicks = TEMPER_TICKS;

        if (level instanceof ServerLevel serverLevel) {
            double x = worldPosition.getX() + 0.5;
            double y = worldPosition.getY() + 9.0 / 16.0;
            double z = worldPosition.getZ() + 0.5;
            serverLevel.sendParticles(ParticleTypes.CLOUD, x, y + 0.15, z,
                    6, 0.12, 0.04, 0.12, 0.01);
            serverLevel.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_CHIME.value(),
                    SoundSource.BLOCKS, 0.6F, 1.4F);
            Player player = serverLevel.getNearestPlayer(x, y, z, 8.0, false);
            if (player != null) {
                player.displayClientMessage(Component.translatable("message.forgecraft.temper.done"), true);
            }
        }

        setChanged();
        syncTempering();
    }

    /** 炉沿上那件；没有就是空栈。 */
    public ItemStack getTemperingStack() {
        return tempering;
    }

    /** 回火计到哪了，0–{@link #TEMPER_TICKS}；回火格空着给 0。 */
    public int getTemperTicks() {
        return tempering.isEmpty() ? 0 : temperTicks;
    }

    /** 这一件是不是已经回完、等着取。 */
    public boolean isTemperingDone() {
        return isTempered(tempering);
    }

    /** 能不能进回火格：只有待回火的件。 */
    public static boolean isTemperable(ItemStack stack) {
        return stack.getItem() instanceof ForgePartItem
                && ForgePartItem.dataOf(stack).state() == PartState.TO_TEMPER;
    }

    /** 件已经回过火。 */
    public static boolean isTempered(ItemStack stack) {
        return stack.getItem() instanceof ForgePartItem
                && ForgePartItem.dataOf(stack).state() == PartState.FINISHED;
    }

    /** 回火格变了：把炉子的更新包发给客户端，炉沿上那件才画得出来。 */
    private void syncTempering() {
        if (level != null && !level.isClientSide) {
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_ALL);
        }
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
            case DATA_TEMPER_TICKS -> getTemperTicks();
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

    /**
     * 客户端也要知道炉沿上有没有件，BER 才画得出来。
     *
     * <p>默认的更新标签是空 tag、更新包是 null，所以两个都要覆写；
     * 回火格一变就 {@link #syncTempering()} 推一次。
     */
    @Override
    public CompoundTag getUpdateTag(@NotNull HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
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
        if (!stock.isEmpty()) {
            tag.put("Stock", stock.save(registries));
        }
        if (!tempering.isEmpty()) {
            tag.put("Tempering", tempering.save(registries));
        }
        tag.putInt("TemperTicks", temperTicks);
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
        stock = tag.contains("Stock") ? ItemStack.parseOptional(registries, tag.getCompound("Stock")) : ItemStack.EMPTY;
        tempering = tag.contains("Tempering")
                ? ItemStack.parseOptional(registries, tag.getCompound("Tempering"))
                : ItemStack.EMPTY;
        temperTicks = Math.clamp(tag.getInt("TemperTicks"), 0, TEMPER_TICKS);
        if (tempering.isEmpty()) {
            temperTicks = 0;
        } else if (isTempered(tempering)) {
            temperTicks = TEMPER_TICKS;
        } else if (!isTemperable(tempering)) {
            // 旧档或坏档：不是待回火的件就丢掉，别让它卡在格子里。
            tempering = ItemStack.EMPTY;
            temperTicks = 0;
        }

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
        return 3;
    }

    @Override
    public boolean isEmpty() {
        return fuel.isEmpty() && stock.isEmpty() && tempering.isEmpty();
    }

    @Override
    @NotNull
    public ItemStack getItem(int slot) {
        return switch (slot) {
            case SLOT_FUEL -> fuel;
            case SLOT_STOCK -> stock;
            case SLOT_TEMPER -> tempering;
            default -> ItemStack.EMPTY;
        };
    }

    @Override
    @NotNull
    public ItemStack removeItem(int slot, int amount) {
        ItemStack target = getItem(slot);
        if (amount <= 0 || target.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack removed = target.split(amount);
        if (slot == SLOT_TEMPER && tempering.isEmpty()) {
            tempering = ItemStack.EMPTY;
            temperTicks = 0;
            syncTempering();
        }
        if (!removed.isEmpty()) {
            setChanged();
            updateBlockState();
        }
        return removed;
    }

    @Override
    @NotNull
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack removed = getItem(slot);
        switch (slot) {
            case SLOT_FUEL -> fuel = ItemStack.EMPTY;
            case SLOT_STOCK -> stock = ItemStack.EMPTY;
            case SLOT_TEMPER -> {
                tempering = ItemStack.EMPTY;
                temperTicks = 0;
            }
            default -> {
                return ItemStack.EMPTY;
            }
        }
        return removed;
    }

    @Override
    public void setItem(int slot, @NotNull ItemStack stack) {
        switch (slot) {
            case SLOT_FUEL -> fuel = stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
            case SLOT_STOCK -> stock = stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
            case SLOT_TEMPER -> {
                tempering = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
                temperTicks = 0;
                syncTempering();
            }
            default -> {
                return;
            }
        }
        setChanged();
        updateBlockState();
    }

    @Override
    public boolean canPlaceItem(int slot, @NotNull ItemStack stack) {
        return switch (slot) {
            case SLOT_FUEL -> isFuel(stack);
            case SLOT_STOCK -> StockHeat.isHeatable(stack);
            case SLOT_TEMPER -> isTemperable(stack);
            default -> false;
        };
    }

    @Override
    public void clearContent() {
        fuel = ItemStack.EMPTY;
        stock = ItemStack.EMPTY;
        tempering = ItemStack.EMPTY;
        temperTicks = 0;
        setChanged();
        updateBlockState();
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

}
