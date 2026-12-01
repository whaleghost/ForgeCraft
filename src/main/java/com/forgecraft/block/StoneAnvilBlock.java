package com.forgecraft.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 石砧：单方块，只有一块平面，装不上砧具（见 docs/结构.md §2）。
 *
 * <p>造型照原版铁砧的四段——底座、肩、腰、砧面——尺寸逐格搬过来，不做倒角：
 * 石头砧是粗活，用不着那么精细。模型沿 z 轴拉长，所以方块带朝向，
 * 碰撞箱跟着朝向在 x / z 两套之间切换。
 */
public class StoneAnvilBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<StoneAnvilBlock> CODEC = simpleCodec(StoneAnvilBlock::new);

    /** 砧体沿 z 轴拉长时（facing = north / south）的碰撞箱。 */
    private static final VoxelShape SHAPE_Z = Shapes.or(
            box(2.0, 0.0, 2.0, 14.0, 4.0, 14.0),
            box(4.0, 4.0, 3.0, 12.0, 5.0, 13.0),
            box(6.0, 5.0, 4.0, 10.0, 10.0, 12.0),
            box(3.0, 10.0, 0.0, 13.0, 16.0, 16.0));

    /** 转过 90° 之后（facing = east / west）：x 和 z 的长短对调。 */
    private static final VoxelShape SHAPE_X = Shapes.or(
            box(2.0, 0.0, 2.0, 14.0, 4.0, 14.0),
            box(3.0, 4.0, 4.0, 13.0, 5.0, 12.0),
            box(4.0, 5.0, 6.0, 12.0, 10.0, 10.0),
            box(0.0, 10.0, 3.0, 16.0, 16.0, 13.0));

    public StoneAnvilBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    public MapCodec<StoneAnvilBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? SHAPE_X : SHAPE_Z;
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }
}
