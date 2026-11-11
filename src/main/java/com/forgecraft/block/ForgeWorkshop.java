package com.forgecraft.block;

import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Locates the other pieces of a workshop around a given block.
 */
public final class ForgeWorkshop {
    private ForgeWorkshop() {
    }

    @Nullable
    public static ForgeHearthBlockEntity findHearth(Level level, BlockPos center, int radius) {
        return find(level, center, radius, ForgeHearthBlockEntity.class);
    }

    @Nullable
    public static QuenchBarrelBlockEntity findBarrel(Level level, BlockPos center, int radius) {
        return find(level, center, radius, QuenchBarrelBlockEntity.class);
    }

    @Nullable
    public static ForgeAnvilBlockEntity findAnvil(Level level, BlockPos center, int radius) {
        return find(level, center, radius, ForgeAnvilBlockEntity.class);
    }

    /** Finds the closest block entity of the wanted type in a small cube. */
    @Nullable
    public static <T extends BlockEntity> T find(Level level, BlockPos center, int radius, Class<T> type) {
        T best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius),
                center.offset(radius, radius, radius))) {
            BlockEntity be = level.getBlockEntity(pos);
            if (type.isInstance(be)) {
                double distance = pos.distSqr(center);
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = type.cast(be);
                }
            }
        }
        return best;
    }

    /** Finds the first block entity of the wanted type straight in front of a block. */
    @Nullable
    public static <T extends BlockEntity> T findInFront(Level level, BlockPos pos, BlockState state,
                                                        net.minecraft.core.Direction facing, int distance, Class<T> type) {
        for (int i = 1; i <= distance; i++) {
            BlockEntity be = level.getBlockEntity(pos.relative(facing, i));
            if (type.isInstance(be)) {
                return type.cast(be);
            }
        }
        return null;
    }

    public static boolean anyMatch(Level level, BlockPos center, int radius, Predicate<BlockEntity> predicate) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius),
                center.offset(radius, radius, radius))) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be != null && predicate.test(be)) {
                return true;
            }
        }
        return false;
    }
}
