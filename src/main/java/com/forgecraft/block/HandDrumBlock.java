package com.forgecraft.block;

import com.forgecraft.forging.BellowsTier;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 手鼓：贴邻砖炉才生效的风箱，第一档（docs/工具.md §3）。
 *
 * <p>皮囊躺在地上，木嘴朝外；{@code facing} 就是嘴指的方向。放置时若四侧贴着砖炉，
 * 嘴自动对准炉子；旁边没有炉子时嘴朝向放置者（原版朝向方块的惯例）。
 *
 * <p>木嘴端面压在 z=0，贴到砖炉旁边时正好顶在炉壁上；砖炉的火窗在 y 3–6（第 4–6 行），
 * 嘴在 y 3–5，下沿齐平、整段落在窗口里，不会顶在砖上。
 *
 * <p>鼓风：右键按住，原版每 4 tick 重发一次交互，每次把炉子的“还在鼓”续上；
 * 炉子必须正烧着。方块物品要先潜行才放得下，否则右键也是鼓风。
 * 风压与天花板见 {@link BellowsTier}；木嘴没对着炉子、炉子没点火都只回一句提示，不升温。
 */
public class HandDrumBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<HandDrumBlock> CODEC = simpleCodec(HandDrumBlock::new);

    /**
     * 嘴朝北（-Z）时的选形，由 hand_drum.json 的七个元素并成三块：
     * 囊身、囊颈加束口绳、木嘴。
     */
    private static final VoxelShape SHAPE_NORTH = Shapes.or(
            box(1.0, 0.0, 4.0, 15.0, 7.0, 15.0),
            box(5.0, 2.0, 2.0, 11.0, 5.0, 5.0),
            box(7.0, 3.0, 0.0, 9.0, 5.0, 3.0));

    private static final VoxelShape SHAPE_EAST = rotateClockwise(SHAPE_NORTH);
    private static final VoxelShape SHAPE_SOUTH = rotateClockwise(SHAPE_EAST);
    private static final VoxelShape SHAPE_WEST = rotateClockwise(SHAPE_SOUTH);

    public HandDrumBlock(Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<HandDrumBlock> codec() {
        return CODEC;
    }

    /**
     * 父类 {@link HorizontalDirectionalBlock} 只给了 {@link #FACING} 这个属性对象和
     * rotate/mirror，**不负责注册**——子类各自加。少了这一段，放置时 setValue 会抛异常，
     * blockstate 也读不到 facing。
     */
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /**
     * 朝向：**贴着砖炉放时嘴自动对准炉子**，这是它唯一有意义的摆法。
     *
     * <p>旁边没有炉子（纯装饰）时退回原版朝向方块的惯例——嘴冲着你。
     * 早先按“玩家视线”放，实测经常背对炉子：站的位置一偏，嘴就指到别处去了。
     */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = furnaceBeside(context.getLevel(), context.getClickedPos());
        if (facing == null) {
            facing = context.getHorizontalDirection().getOpposite();
        }
        return defaultBlockState().setValue(FACING, facing);
    }

    /**
     * 这一格四侧有没有砖炉，有就把嘴指过去。
     *
     * <p>四边都贴炉时（墙角）取 {@link Direction.Plane#HORIZONTAL} 的第一项，
     * 这种情况本来就少见。
     */
    private static Direction furnaceBeside(Level level, BlockPos pos) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            if (level.getBlockState(pos.relative(direction)).getBlock() instanceof BrickFurnaceBlock) {
                return direction;
            }
        }
        return null;
    }

    /**
     * 鼓风：右键按住，手鼓把风从木嘴灌进贴邻的砖炉。
     *
     * <p>原版按住右键每 4 tick 重发一次交互，所以“按住”天然就是连吹；
     * 每次交互只把炉子的鼓风计时续上，升压与回落都在炉子那边按 tick 走。
     * 动作栏报当前炉温，松手后自动消失；声音与火星由炉子节流。
     */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide) {
            Direction facing = state.getValue(FACING);
            BlockPos furnacePos = pos.relative(facing);
            if (level.getBlockState(furnacePos).getBlock() instanceof BrickFurnaceBlock
                    && level.getBlockEntity(furnacePos) instanceof BrickFurnaceBlockEntity furnace) {
                if (furnace.blow(pos, facing, BellowsTier.HAND_DRUM)) {
                    player.displayClientMessage(Component.translatable(
                            "message.forgecraft.hand_drum.temperature", furnace.getTemperature()), true);
                } else {
                    player.displayClientMessage(Component.translatable(
                            "message.forgecraft.hand_drum.furnace_unlit"), true);
                }
            } else {
                boolean furnaceNearby = furnaceBeside(level, pos) != null;
                player.displayClientMessage(Component.translatable(furnaceNearby
                        ? "message.forgecraft.hand_drum.wrong_side"
                        : "message.forgecraft.hand_drum.no_furnace"), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case EAST -> SHAPE_EAST;
            case SOUTH -> SHAPE_SOUTH;
            case WEST -> SHAPE_WEST;
            default -> SHAPE_NORTH;
        };
    }

    /**
     * 绕 Y 轴顺时针转 90°——blockstate 里的 {@code y: 90} 就是这个方向：
     * 北面转到东面，所以 (x, z) 变成 (16 - z, x)。
     *
     * <p>注意单位：{@code toAabbs()} 给的是 0–1 的方块坐标，{@code box()} 收的是像素、
     * 内部再除以 16。这里直接用 {@link Shapes#box} 在 0–1 空间里算，两边对齐；
     * 写成 {@code box(16 - maxZ, ...)} 会把形状缩到角落的十几分之一，看不出错，
     * 但那个朝向的方块既点不中、也挖不掉。
     */
    private static VoxelShape rotateClockwise(VoxelShape shape) {
        VoxelShape rotated = Shapes.empty();
        for (AABB part : shape.toAabbs()) {
            rotated = Shapes.or(rotated, Shapes.box(
                    1.0 - part.maxZ, part.minY, part.minX,
                    1.0 - part.minZ, part.maxY, part.maxX));
        }
        return rotated;
    }
}
