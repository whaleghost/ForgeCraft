package com.forgecraft.event;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.entity.player.PlayerDestroyItemEvent;
import com.forgecraft.ForgeCraft;
import com.forgecraft.ForgeCraftConfig;
import com.forgecraft.core.BladeCoreData;
import com.forgecraft.core.ForgeData;
import com.forgecraft.core.ForgeDataUtils;
import com.forgecraft.core.ForgeMark;
import com.forgecraft.core.ShatterCause;
import com.forgecraft.item.SignatureAxeItem;
import com.forgecraft.item.SignatureKind;
import com.forgecraft.item.SignatureMaceItem;
import com.forgecraft.item.SignatureSwordItem;
import com.forgecraft.registry.ModComponents;
import com.forgecraft.registry.ModItems;

/**
 * Combat side of the forge: attribute bonuses, mark effects, signature weapon
 * effects and the unified shatter rule when a weapon's durability runs out.
 */
@EventBusSubscriber(modid = ForgeCraft.MOD_ID)
public final class ForgeCombatEvents {
    private static final ResourceLocation RANK_DAMAGE = ForgeCraft.id("rank_damage");
    private static final ResourceLocation RANK_SPEED = ForgeCraft.id("rank_speed");

    private ForgeCombatEvents() {
    }

    @SubscribeEvent
    static void onItemAttributes(ItemAttributeModifierEvent event) {
        ForgeData data = ForgeDataUtils.get(event.getItemStack());
        if (data == null) {
            return;
        }
        double damage = ForgeDataUtils.damageBonus(data);
        double speed = ForgeDataUtils.attackSpeedBonus(data);
        if (data.hasScar(com.forgecraft.core.Scar.QUENCH_BURN)) {
            speed -= 0.10D;
        }
        if (damage != 0.0D) {
            event.addModifier(Attributes.ATTACK_DAMAGE,
                    new AttributeModifier(RANK_DAMAGE, damage, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                    EquipmentSlotGroup.MAINHAND);
        }
        if (speed != 0.0D) {
            event.addModifier(Attributes.ATTACK_SPEED,
                    new AttributeModifier(RANK_SPEED, speed, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                    EquipmentSlotGroup.MAINHAND);
        }
    }

    @SubscribeEvent
    static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker)) {
            return;
        }
        ItemStack weapon = attacker.getMainHandItem();
        ForgeData data = ForgeDataUtils.get(weapon);
        if (data == null) {
            return;
        }
        LivingEntity target = event.getEntity();
        boolean undead = target.getType().is(EntityTypeTags.UNDEAD);
        boolean arthropod = target.getType().is(EntityTypeTags.ARTHROPOD);
        float amount = event.getAmount();

        int hunt = data.layers(ForgeMark.HUNT);
        if (hunt > 0) {
            amount *= (undead || arthropod) ? (1.0F + 0.10F * hunt) : (1.0F - 0.03F * hunt);
        }
        int ember = data.layers(ForgeMark.EMBER);
        if (ember > 0 && !target.fireImmune()) {
            target.igniteForTicks(60);
        }
        int breach = data.layers(ForgeMark.ARMOR_BREACH);
        if (data.hasScar(com.forgecraft.core.Scar.QUENCH_BURN)) {
            breach += 1;
        }
        if (breach > 0) {
            float armorReduction = Math.min(0.8F, target.getArmorValue() * 0.04F);
            amount += amount * armorReduction * 0.10F * breach;
        }
        if (data.hasScar(com.forgecraft.core.Scar.MELT) && target.isOnFire()) {
            amount *= 1.10F;
        }
        if (data.hasScar(com.forgecraft.core.Scar.SOUL_REND)
                && weapon.getDamageValue() > weapon.getMaxDamage() * 0.7D) {
            amount *= 1.15F;
        }
        if (data.hasScar(com.forgecraft.core.Scar.VENDETTA) && target instanceof Player) {
            amount *= 1.08F;
        }

        Item item = weapon.getItem();
        if (item instanceof SignatureSwordItem signature) {
            if (signature.kind() == SignatureKind.EMBERBLADE && target.isOnFire()) {
                amount *= 1.20F;
            } else if (signature.kind() == SignatureKind.SILVER_NEEDLE && (undead || arthropod)) {
                amount *= 1.10F;
            }
        } else if (item instanceof SignatureAxeItem signature) {
            if (signature.kind() == SignatureKind.GRAVEKEEPER && undead) {
                amount *= 1.20F;
            }
        } else if (item instanceof SignatureMaceItem signature) {
            if (signature.kind() == SignatureKind.INQUISITOR) {
                float armorReduction = Math.min(0.8F, target.getArmorValue() * 0.04F);
                amount += amount * armorReduction * 0.20F;
                if (target instanceof Player) {
                    amount *= 0.90F;
                }
            }
        }

        event.setAmount(amount);
    }

    @SubscribeEvent
    static void onShieldBlock(LivingShieldBlockEvent event) {
        LivingEntity blocker = event.getEntity();
        float bonus = 0.0F;
        for (ItemStack stack : new ItemStack[]{blocker.getMainHandItem(), blocker.getOffhandItem()}) {
            ForgeData data = ForgeDataUtils.get(stack);
            if (data != null) {
                bonus += 0.05F * data.layers(ForgeMark.WARD);
            }
        }
        if (bonus > 0.0F) {
            event.setBlockedDamage(event.getBlockedDamage() * (1.0F + bonus));
        }
    }

    @SubscribeEvent
    static void onKill(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity killer)) {
            return;
        }
        ItemStack weapon = killer.getMainHandItem();
        ForgeData data = ForgeDataUtils.get(weapon);
        if (data == null || !data.has(ForgeMark.TEMPER) || data.rank() < 8) {
            return;
        }
        if (weapon.getDamageValue() > 0) {
            weapon.setDamageValue(weapon.getDamageValue() - 1);
        }
    }

    /**
     * Unified shatter rule: a forged weapon that loses its last durability point
     * leaves a blade core (rank >= +4) instead of simply vanishing.
     */
    @SubscribeEvent
    static void onPlayerDestroyItem(PlayerDestroyItemEvent event) {
        ItemStack original = event.getOriginal();
        ForgeData data = ForgeDataUtils.get(original);
        if (data == null || !original.isDamageableItem()) {
            return;
        }
        Player player = event.getEntity();
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        int rank = data.rank();
        Level level = player.level();
        if (!ForgeCraftConfig.HARDCORE_MODE.get() && (rank >= 4 || ForgeCraftConfig.BLADE_CORES_FOR_BELOW_FOUR.get())) {
            ItemStack core = new ItemStack(ModItems.BLADE_CORE.get());
            core.set(ModComponents.BLADE_CORE.get(), BladeCoreData.of(original, ShatterCause.COMBAT));
            if (!player.getInventory().add(core)) {
                player.drop(core, false);
            }
            if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                serverPlayer.displayClientMessage(
                        net.minecraft.network.chat.Component.translatable("gui.forgecraft.shattered_core",
                                original.getHoverName()), false);
            }
        } else {
            ItemStack scrap = new ItemStack(ModItems.SCRAP_IRON.get(), Math.max(1, rank / 2));
            if (!player.getInventory().add(scrap)) {
                player.drop(scrap, false);
            }
        }
        level.playSound(null, player.blockPosition(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 1.0F, 0.7F);
    }
}