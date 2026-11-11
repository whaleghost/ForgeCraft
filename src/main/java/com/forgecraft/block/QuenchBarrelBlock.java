package com.forgecraft.block;

import com.mojang.serialization.MapCodec;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import com.forgecraft.core.QuenchMediaRegistry;
import com.forgecraft.registry.ModBlockEntities;
import com.forgecraft.registry.ModTags;

/**
 * The quench barrel: holds one quench medium and is the only place where a
 * finished forge can be resolved. Right-click with a medium to swap it, then
 * right-click empty-handed to plunge the neighbouring anvil's weapon.
 */
public class QuenchBarrelBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty FILLED = BooleanProperty.create("filled");

    public QuenchBarrelBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(FILLED, Boolean.FALSE));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return simpleCodec(QuenchBarrelBlock::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, FILLED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new QuenchBarrelBlockEntity(ModBlockEntities.QUENCH_BARREL.get(), pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hitResult) {
        if (!(level.getBlockEntity(pos) instanceof QuenchBarrelBlockEntity barrel)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide) {
            return ItemInteractionResult.sidedSuccess(true);
        }
        if (stack.is(ModTags.QUENCH_MEDIA)) {
            barrel.setMedium(stack, player);
            player.displayClientMessage(Component.translatable("gui.forgecraft.barrel_filled",
                    barrel.medium().getHoverName()), true);
            return ItemInteractionResult.sidedSuccess(false);
        }
        return this.quench(level, pos, barrel, player);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!(level.getBlockEntity(pos) instanceof QuenchBarrelBlockEntity barrel)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        this.quench(level, pos, barrel, player);
        return InteractionResult.CONSUME;
    }

    private ItemInteractionResult quench(Level level, BlockPos pos, QuenchBarrelBlockEntity barrel, Player player) {
        ForgeAnvilBlockEntity anvil = ForgeWorkshop.findAnvil(level, pos, 3);
        if (anvil == null) {
            player.displayClientMessage(Component.translatable("gui.forgecraft.barrel_no_anvil"), true);
            return ItemInteractionResult.sidedSuccess(false);
        }
        if (!anvil.quenchFromBarrel(player, barrel.profile())) {
            return ItemInteractionResult.sidedSuccess(false);
        }
        if (barrel.hasMedium()) {
            barrel.consumeMedium();
        }
        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 0.6F);
        level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 0.7F);
        for (int i = 0; i < 12; i++) {
            level.addParticle(ParticleTypes.CLOUD,
                    pos.getX() + 0.5D + (level.random.nextDouble() - 0.5D) * 0.8D,
                    pos.getY() + 1.0D,
                    pos.getZ() + 0.5D + (level.random.nextDouble() - 0.5D) * 0.8D,
                    0.0D, 0.08D, 0.0D);
        }
        return ItemInteractionResult.sidedSuccess(false);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, net.minecraft.util.RandomSource random) {
        if (!state.getValue(FILLED)) {
            return;
        }
        if (random.nextDouble() < 0.2D) {
            level.addParticle(ParticleTypes.BUBBLE,
                    pos.getX() + 0.2D + random.nextDouble() * 0.6D,
                    pos.getY() + 0.9D,
                    pos.getZ() + 0.2D + random.nextDouble() * 0.6D,
                    0.0D, 0.0D, 0.0D);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof QuenchBarrelBlockEntity barrel) {
            barrel.dropMedium();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}