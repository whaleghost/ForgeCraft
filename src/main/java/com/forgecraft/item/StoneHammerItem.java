package com.forgecraft.item;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 石锤：开局第一件工具，耐久 64，每敲一次掉 1 点。
 *
 * <p>砧、炉、锤击判定都还没做，所以"敲"暂时是右键空挥一下：有挥臂、有石头撞击声、
 * 掉 1 点耐久，先把磨损这条线跑通。等砧的界面落地，界面里的锤击直接调
 * {@link #strike(Level, LivingEntity, InteractionHand)}，磨损规则不用改两遍。
 */
public class StoneHammerItem extends Item {
    /** 64 次锤击。数字示意，待实测（见 docs/GAMEPLAY.md 4）。 */
    public static final int MAX_DAMAGE = 64;

    /** 两次锤击之间至少隔这么久，免得按住右键把耐久刷光；将来由砧的节奏接管。 */
    private static final int SWING_COOLDOWN = 10;

    public StoneHammerItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide()) {
            strike(level, player, hand);
            player.getCooldowns().addCooldown(this, SWING_COOLDOWN);
        }
        return InteractionResultHolder.success(stack);
    }

    /**
     * 敲一下：掉 1 点耐久。耐久归零时由原版处理损坏音与移除。
     *
     * @return 这一下是否真的磨损了（创造模式、手里不是石锤时返回 false）
     */
    public static boolean strike(Level level, LivingEntity user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (!(stack.getItem() instanceof StoneHammerItem)) {
            return false;
        }
        level.playSound(null, user.getX(), user.getY(), user.getZ(),
                SoundEvents.STONE_HIT, SoundSource.PLAYERS, 0.35F, 1.4F);
        if (user instanceof Player player && player.getAbilities().instabuild) {
            return false;
        }
        EquipmentSlot slot = hand == InteractionHand.MAIN_HAND
                ? EquipmentSlot.MAINHAND
                : EquipmentSlot.OFFHAND;
        stack.hurtAndBreak(1, user, slot);
        return true;
    }
}
