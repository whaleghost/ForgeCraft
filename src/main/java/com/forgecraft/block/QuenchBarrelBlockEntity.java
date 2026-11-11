package com.forgecraft.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import com.forgecraft.core.QuenchMediaRegistry;
import com.forgecraft.registry.ModTags;

/**
 * Stores the single quench medium currently in the barrel. An empty barrel is
 * treated as clean water.
 */
public class QuenchBarrelBlockEntity extends BlockEntity {
    private ItemStack medium = ItemStack.EMPTY;

    public QuenchBarrelBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public ItemStack medium() {
        return this.medium;
    }

    public boolean hasMedium() {
        return !this.medium.isEmpty();
    }

    public QuenchMediaRegistry.QuenchProfile profile() {
        return QuenchMediaRegistry.get(this.medium);
    }

    public void setMedium(ItemStack stack, Player player) {
        if (!stack.is(ModTags.QUENCH_MEDIA)) {
            return;
        }
        if (this.hasMedium()) {
            this.giveBack(player, this.medium.copy());
        }
        this.medium = stack.copyWithCount(1);
        stack.shrink(1);
        this.updateFilled();
        this.setChanged();
    }

    public void consumeMedium() {
        if (this.hasMedium()) {
            this.medium.shrink(1);
            this.updateFilled();
            this.setChanged();
        }
    }

    private void updateFilled() {
        if (this.level != null && this.level.getBlockState(this.worldPosition).hasProperty(QuenchBarrelBlock.FILLED)) {
            this.level.setBlock(this.worldPosition, this.level.getBlockState(this.worldPosition)
                    .setValue(QuenchBarrelBlock.FILLED, this.hasMedium()), 3);
        }
    }

    private void giveBack(Player player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    public void dropMedium() {
        if (this.level != null && this.hasMedium()) {
            Containers.dropItemStack(this.level, this.worldPosition.getX(), this.worldPosition.getY() + 1.0D,
                    this.worldPosition.getZ(), this.medium.copy());
            this.medium = ItemStack.EMPTY;
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (this.hasMedium()) {
            tag.put("Medium", this.medium.save(registries));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Medium")) {
            this.medium = ItemStack.parseOptional(registries, tag.getCompound("Medium"));
        }
    }
}
