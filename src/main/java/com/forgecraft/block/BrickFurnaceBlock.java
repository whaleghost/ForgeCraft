package com.forgecraft.block;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 砖炉：单方块、坑状、贴地砌（见 docs/结构.md §1）。
 *
 * <p>造型是一圈砖沿围住下沉的炉膛，炉底那块既是炭床也是炉底：
 * 同一个几何，三种态只换炉底贴图——裸砖底（没料）、炭（有料未点）、火（烧着）。
 * 三种态的碰撞箱与选形完全一致。
 *
 * <p>状态机还没接：装料、点火、鼓风、炉温要等炉温那一轮定稿（docs/GAMEPLAY.md §4）。
 * 现在只把 state 属性与模型挂上，可以用 /setblock 手动切态看效果。
 */
public class BrickFurnaceBlock extends Block {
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
