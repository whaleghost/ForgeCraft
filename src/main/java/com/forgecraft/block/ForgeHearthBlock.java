package com.forgecraft.block;

import com.mojang.serialization.MapCodec;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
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
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import com.forgecraft.core.FuelRegistry;
import com.forgecraft.registry.ModBlockEntities;

/**
 * The forge hearth (design 4.3): it is the only heat source of the workshop.
 * Fuel goes in here, the neighbouring anvil draws its temperature from it and
 * the bellows stokes it.
 */
public class ForgeHearthBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public ForgeHearthBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(LIT, Boolean.FALSE));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return simpleCodec(ForgeHearthBlock::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(LIT, Boolean.FALSE);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ForgeHearthBlockEntity(ModBlockEntities.FORGE_HEARTH.get(), pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return (lvl, pos, st, be) -> {
            if (be instanceof ForgeHearthBlockEntity hearth) {
                ForgeHearthBlockEntity.serverTick(lvl, pos, st, hearth);
            }
        };
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hitResult) {
        if (level.getBlockEntity(pos) instanceof ForgeHearthBlockEntity hearth) {
            if (level.isClientSide) {
                return ItemInteractionResult.sidedSuccess(true);
            }
            if (FuelRegistry.isFuel(stack)) {
                if (hearth.addFuel(stack)) {
                    player.displayClientMessage(Component.translatable("gui.forgecraft.hearth_fueled",
                            hearth.burnSeconds(), hearth.maxHeat()), true);
                }
            } else if (!stack.isEmpty()) {
                player.displayClientMessage(Component.translatable("gui.forgecraft.hearth_needs_fuel"), true);
            } else {
                hearth.describe(player);
            }
            return ItemInteractionResult.sidedSuccess(false);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof ForgeHearthBlockEntity hearth) {
            hearth.describe(player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) {
            return;
        }
        double x = pos.getX() + 0.5D;
        double y = pos.getY() + 0.9D;
        double z = pos.getZ() + 0.5D;
        for (int i = 0; i < 2; i++) {
            level.addParticle(ParticleTypes.FLAME,
                    x + (random.nextDouble() - 0.5D) * 0.4D, y, z + (random.nextDouble() - 0.5D) * 0.4D,
                    0.0D, 0.01D, 0.0D);
        }
        if (random.nextDouble() < 0.35D) {
            level.addParticle(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE,
                    x + (random.nextDouble() - 0.5D) * 0.3D, y + 0.2D, z + (random.nextDouble() - 0.5D) * 0.3D,
                    0.0D, 0.03D, 0.0D);
        }
    }
}