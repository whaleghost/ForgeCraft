package com.forgecraft.entity;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import com.forgecraft.registry.ModItems;

/**
 * The Time Traveler: a clockmaker who wanders at dusk, sells exactly one
 * clockwork of regret per visit and vanishes when attacked.
 */
public class TimeTraveler extends PathfinderMob {
    /** Fixed, deliberately brutal price (design 2.5). */
    public static final List<Price> PRICE = List.of(
            new Price(Items.NETHERITE_BLOCK, 1),
            new Price(Items.DIAMOND, 32),
            new Price(Items.EMERALD_BLOCK, 16));

    private static final String SOLD_OUT_TAG = "ForgeCraftSoldOut";

    private boolean soldOut;

    public TimeTraveler(EntityType<? extends TimeTraveler> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH, 20.0D)
                .add(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED, 0.25D)
                .add(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.6D));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide) {
            this.level().playSound(null, this.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.NEUTRAL, 1.0F, 0.5F);
            if (this.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY(0.5D), this.getZ(),
                        30, 0.4D, 0.8D, 0.4D, 0.02D);
            }
            this.discard();
        }
        return false;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (this.level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (this.soldOut) {
            player.displayClientMessage(Component.translatable("message.forgecraft.traveler_sold_out"), false);
            return InteractionResult.CONSUME;
        }
        if (!hasPrice(player)) {
            player.displayClientMessage(Component.translatable("message.forgecraft.traveler_price",
                    Component.translatable("block.minecraft.netherite_block"), 1,
                    Component.translatable("item.minecraft.diamond"), 32,
                    Component.translatable("block.minecraft.emerald_block"), 16), false);
            player.displayClientMessage(Component.translatable("message.forgecraft.traveler_quote"), false);
            return InteractionResult.CONSUME;
        }
        consumePrice(player);
        ItemStack clockwork = new ItemStack(ModItems.CLOCKWORK_OF_REGRET.get());
        if (!player.getInventory().add(clockwork)) {
            player.drop(clockwork, false);
        }
        this.soldOut = true;
        this.level().playSound(null, this.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.7F, 0.6F);
        player.displayClientMessage(Component.translatable("message.forgecraft.traveler_sold"), false);
        return InteractionResult.CONSUME;
    }

    private static boolean hasPrice(Player player) {
        for (Price price : PRICE) {
            if (count(player, price.item()) < price.count()) {
                return false;
            }
        }
        return true;
    }

    private static int count(Player player, Item item) {
        int total = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(item)) {
                total += stack.getCount();
            }
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (stack.is(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static void consumePrice(Player player) {
        for (Price price : PRICE) {
            int remaining = price.count();
            for (ItemStack stack : player.getInventory().items) {
                if (remaining <= 0) {
                    break;
                }
                if (stack.is(price.item())) {
                    int take = Math.min(remaining, stack.getCount());
                    stack.shrink(take);
                    remaining -= take;
                }
            }
            for (ItemStack stack : player.getInventory().offhand) {
                if (remaining <= 0) {
                    break;
                }
                if (stack.is(price.item())) {
                    int take = Math.min(remaining, stack.getCount());
                    stack.shrink(take);
                    remaining -= take;
                }
            }
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide) {
            long time = this.level().getDayTime() % 24000L;
            // Leaves at dawn.
            if (time < 11000L && this.tickCount > 100) {
                this.discard();
            }
            if (this.tickCount > 24000) {
                this.discard();
            }
        }
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean(SOLD_OUT_TAG, this.soldOut);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.soldOut = tag.getBoolean(SOLD_OUT_TAG);
    }

    public boolean isSoldOut() {
        return this.soldOut;
    }

    @Override
    public Component getName() {
        return Component.translatable("entity.forgecraft.time_traveler");
    }

    public record Price(Item item, int count) {
    }
}