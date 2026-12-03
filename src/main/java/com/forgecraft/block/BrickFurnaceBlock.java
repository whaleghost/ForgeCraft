package com.forgecraft.block;

import com.forgecraft.registry.ModBlockEntities;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 砖炉：单方块、坑状、贴地砌（见 docs/工具.md §3）。
 *
 * <p>造型是一圈砖沿围住下沉的炉膛，炉底那块既是炭床也是炉底：
 * 同一个几何，三种态只换炉底贴图——裸砖底（没料）、炭（有料未点）、火（烧着）。
 * 三种态的碰撞箱与选形完全一致。
 *
 * <p>炉温、燃料、烧料、回火、鼓风与燃烧进度在 {@link BrickFurnaceBlockEntity} 里；右键开炉门
 * （{@code BrickFurnaceScreen}），燃料、料与待回火的件放进界面里的三格，打火石或火焰弹点火。
 */
public class BrickFurnaceBlock extends BaseEntityBlock {
    public static final MapCodec<BrickFurnaceBlock> CODEC = simpleCodec(BrickFurnaceBlock::new);

    /** 炉的状态：没料、有料未点、烧着。序列化名与 blockstate 里的取值一致。 */
    public static final EnumProperty<State> STATE = EnumProperty.create("state", State.class);

    /** 砖沿 9 高，炉膛下沉到 5（炭床顶面）。 */
    private static final VoxelShape SHAPE = Shapes.or(
            box(0.0, 0.0, 0.0, 16.0, 9.0, 3.0),
            box(0.0, 0.0, 13.0, 16.0, 9.0, 16.0),
            box(0.0, 0.0, 3.0, 3.0, 9.0, 13.0),
            box(13.0, 0.0, 3.0, 16.0, 9.0, 13.0),
            box(3.0, 0.0, 3.0, 13.0, 5.0, 13.0));

    public BrickFurnaceBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(STATE, State.EMPTY));
    }

    @Override
    public MapCodec<BrickFurnaceBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STATE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** BaseEntityBlock 默认是 INVISIBLE（留给 BER 方块）；砖炉用的是普通模型。 */
    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BrickFurnaceBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide
                ? null
                : createTickerHelper(type, ModBlockEntities.BRICK_FURNACE.get(), BrickFurnaceBlockEntity::tick);
    }

    @Override
    protected MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof BrickFurnaceBlockEntity furnace ? furnace : null;
    }

    /**
     * 拆炉：把燃料格里剩下的燃料倒在原地。
     *
     * <p>正烧的那一根在点火时已经预付，烧完就没了，拆炉也不会还；
     * 掉的是格子里还没动的那一摞。走向原版 {@link Containers#dropContentsOnDestroy}，
     * 方块实体还挂着（且实现了 {@code Container}）时才分发。
     */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        Containers.dropContentsOnDestroy(state, newState, level, pos);
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    /** 空手右键：开炉门。 */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof BrickFurnaceBlockEntity furnace) {
            player.openMenu(furnace, buffer -> buffer.writeBlockPos(pos));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * 手持东西右键：燃料装炉、打火石/火焰弹点火；其余物品开炉门，
     * 方块物品潜行时让位给放置。
     */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (stack.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!(level.getBlockEntity(pos) instanceof BrickFurnaceBlockEntity furnace)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        boolean fireStarter = stack.is(Items.FLINT_AND_STEEL) || stack.is(Items.FIRE_CHARGE);
        if (fireStarter) {
            if (!level.isClientSide) {
                if (furnace.ignite()) {
                    boolean fireCharge = stack.is(Items.FIRE_CHARGE);
                    if (fireCharge) {
                        stack.consume(1, player);
                        level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
                    } else {
                        stack.hurtAndBreak(1, player,
                                hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
                        level.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
                    }
                } else {
                    player.displayClientMessage(Component.translatable(furnace.isLit()
                            ? "message.forgecraft.brick_furnace.already_lit"
                            : "message.forgecraft.brick_furnace.no_fuel"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        // 其余物品（包括燃料、料与待回火的件）都开炉门；三格在界面里放。
        // 方块物品：普通右键开炉门，潜行才让它照常放置。
        if (stack.getItem() instanceof BlockItem && player.isShiftKeyDown()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        if (!level.isClientSide) {
            player.openMenu(furnace, buffer -> buffer.writeBlockPos(pos));
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** 炉的三态，对应 blockstates/brick_furnace.json 里的三行变体。 */
    public enum State implements StringRepresentable {
        /** 炉底裸砖，没有燃料。 */
        EMPTY("empty"),
        /** 铺了燃料，还没点。 */
        FUELED("fueled"),
        /** 烧着，火窗透光。 */
        LIT("lit");

        public static final Codec<State> CODEC = StringRepresentable.fromEnum(State::values);

        private final String name;

        State(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }
}
