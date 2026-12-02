package com.forgecraft.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 淬火槽：一个石砌的矮槽，装水用（docs/结构.md §1 自建工坊那一栏）。
 *
 * <p>这一版只有“有没有水”一个态，没有容量、没有次数：舀一桶水倒进去就永久是满的，
 * 空桶右键把那桶水舀回来（后期换别的淬火介质就从这里接）。水不耗、不降温、不参与淬火，
 * 淬火本体留给后续，这一版不碰。
 *
 * <p>所以它不需要方块实体：状态就一个 {@link #FILLED}，进存档靠方块态就行。
 * 要换成别的介质时，这里再加“介质种类”或把水量放回方块实体里。
 *
 * <p>造型刻意与砖炉分开：砖炉是 9 高的坑、三面火窗、炉底换贴图；
 * 淬火槽是 9 高的矮槽、槽沿与内壁磨光石、水面单独一层模型。
 * 两种态只差那层水面，碰撞箱与选形完全一致。
 */
public class QuenchingTroughBlock extends Block {
    public static final MapCodec<QuenchingTroughBlock> CODEC = simpleCodec(QuenchingTroughBlock::new);

    /**
     * 槽里有没有水。只驱动水面那一层模型：
     * {@code blockstates/quenching_trough.json} 用 multipart 把槽体与水面叠起来，
     * 水面带 {@code render_type: translucent} 与 {@code tintindex 0}，材质引用原版水。
     */
    public static final BooleanProperty FILLED = BooleanProperty.create("filled");

    /** 槽底 3 厚、槽壁 2 厚、槽沿 9 高，与 quenching_trough_body.json 的五个元素一一对应。 */
    private static final VoxelShape SHAPE = Shapes.or(
            box(0.0, 0.0, 0.0, 16.0, 3.0, 16.0),
            box(0.0, 3.0, 0.0, 16.0, 9.0, 2.0),
            box(0.0, 3.0, 14.0, 16.0, 9.0, 16.0),
            box(0.0, 3.0, 2.0, 2.0, 9.0, 14.0),
            box(14.0, 3.0, 2.0, 16.0, 9.0, 14.0));

    public QuenchingTroughBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FILLED, false));
    }

    @Override
    public MapCodec<QuenchingTroughBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FILLED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /**
     * 水桶倒水、空桶舀水。
     *
     * <p>只在服务端改方块态与手里的桶，客户端返回成功但不做事——桶的换手由服务端做完再同步下来，
     * 这样不会先在客户端演一遍、再被服务端改回来。两个桶的换手都走 {@link ItemUtils#createFilledResult}，
     * 创造模式不会白拿一桶。
     *
     * <p>灌满的槽再拿水桶右键、空的槽拿空桶右键，都落回原版行为（往地上倒水会因为这一格不可替换而失败），
     * 不额外拦。
     */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hitResult) {
        boolean filled = state.getValue(FILLED);

        if (stack.is(Items.WATER_BUCKET) && !filled) {
            if (!level.isClientSide) {
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BUCKET)));
                level.setBlock(pos, state.setValue(FILLED, true), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        if (stack.is(Items.BUCKET) && filled) {
            if (!level.isClientSide) {
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.WATER_BUCKET)));
                level.setBlock(pos, state.setValue(FILLED, false), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
}
