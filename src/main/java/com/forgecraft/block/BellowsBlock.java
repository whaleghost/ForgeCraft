package com.forgecraft.block;

import com.mojang.serialization.MapCodec;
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
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import com.forgecraft.registry.ModBlocks;
import com.forgecraft.registry.ModBlockEntities;

/**
 * The bellows: right-click (or feed redstone) to push air into the lit hearth
 * and raise the neighbouring anvil's heat for a moment.
 */
public class BellowsBlock extends HorizontalDirectionalBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    public BellowsBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return simpleCodec(BellowsBlock::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hitResult) {
        return this.pump(level, pos, state, player);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        ItemInteractionResult result = this.pump(level, pos, state, player);
        return result == ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
                ? InteractionResult.PASS : InteractionResult.sidedSuccess(level.isClientSide);
    }

    private ItemInteractionResult pump(Level level, BlockPos pos, BlockState state, Player player) {
        if (level.isClientSide) {
            return ItemInteractionResult.sidedSuccess(true);
        }
        ForgeAnvilBlockEntity anvil = ForgeWorkshop.findInFront(level, pos, state, state.getValue(FACING), 2,
                ForgeAnvilBlockEntity.class);
        if (anvil == null) {
            anvil = ForgeWorkshop.findAnvil(level, pos, 3);
            if (anvil != null && anvil.getBlockPos().distSqr(pos) > 9.0D) {
                anvil = null;
            }
        }
        if (anvil == null) {
            player.displayClientMessage(Component.translatable("gui.forgecraft.bellows_no_anvil"), true);
            return ItemInteractionResult.sidedSuccess(false);
        }
        if (!anvil.pumpBellows(player)) {
            return ItemInteractionResult.sidedSuccess(false);
        }
        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6F, 1.6F);
        for (int i = 0; i < 8; i++) {
            level.addParticle(ParticleTypes.CLOUD,
                    pos.getX() + 0.5D + (level.random.nextDouble() - 0.5D) * 0.6D,
                    pos.getY() + 0.5D,
                    pos.getZ() + 0.5D + (level.random.nextDouble() - 0.5D) * 0.6D,
                    0.0D, 0.02D, 0.0D);
        }
        return ItemInteractionResult.sidedSuccess(false);
    }
}