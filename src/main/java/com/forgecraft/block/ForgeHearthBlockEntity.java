package com.forgecraft.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import com.forgecraft.core.FuelRegistry;

/**
 * Holds one fuel charge at a time. The hearth burns down, the anvil beside it
 * follows {@link #maxHeat()} and the bellows can stoke it further.
 */
public class ForgeHearthBlockEntity extends BlockEntity {
    private static final int MAX_FUEL_STACK_TICKS = 24000;

    private int burnTime;
    private int maxHeat;

    public ForgeHearthBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ForgeHearthBlockEntity hearth) {
        if (level.isClientSide) {
            return;
        }
        if (hearth.burnTime > 0) {
            hearth.burnTime--;
            if (hearth.burnTime <= 0) {
                hearth.burnTime = 0;
                hearth.maxHeat = 0;
            }
        }
        boolean lit = hearth.isLit();
        if (state.hasProperty(ForgeHearthBlock.LIT) && state.getValue(ForgeHearthBlock.LIT) != lit) {
            level.setBlock(pos, state.setValue(ForgeHearthBlock.LIT, lit), 3);
        }
        if (lit && level.getGameTime() % 40L == 0L) {
            hearth.setChanged();
        }
    }

    public boolean isLit() {
        return this.burnTime > 0 && this.maxHeat > 0;
    }

    public int maxHeat() {
        return this.isLit() ? this.maxHeat : 0;
    }

    public int burnSeconds() {
        return (this.burnTime + 19) / 20;
    }

    public boolean addFuel(ItemStack stack) {
        FuelRegistry.FuelProfile profile = FuelRegistry.get(stack);
        if (!FuelRegistry.isFuel(stack)) {
            return false;
        }
        if (this.level != null) {
            stack.shrink(1);
            this.burnTime = Math.min(MAX_FUEL_STACK_TICKS, this.burnTime + profile.burnTicks());
            this.maxHeat = Math.max(this.maxHeat, profile.maxHeat());
            this.setChanged();
            if (this.level.getBlockState(this.worldPosition).hasProperty(ForgeHearthBlock.LIT)) {
                this.level.setBlock(this.worldPosition,
                        this.level.getBlockState(this.worldPosition).setValue(ForgeHearthBlock.LIT, Boolean.TRUE), 3);
            }
            return true;
        }
        return false;
    }

    public void describe(Player player) {
        if (this.isLit()) {
            player.displayClientMessage(Component.translatable("gui.forgecraft.hearth_status",
                    this.burnSeconds(), this.maxHeat()), true);
        } else {
            player.displayClientMessage(Component.translatable("gui.forgecraft.hearth_cold"), true);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("BurnTime", this.burnTime);
        tag.putInt("MaxHeat", this.maxHeat);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.burnTime = tag.getInt("BurnTime");
        this.maxHeat = tag.getInt("MaxHeat");
    }
}