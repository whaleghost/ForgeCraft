package com.forgecraft.core;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.util.Mth;
import com.forgecraft.registry.ModComponents;
import com.forgecraft.registry.ModTags;

/**
 * Small helpers for reading/writing {@link ForgeData} on item stacks.
 */
public final class ForgeDataUtils {
    private ForgeDataUtils() {
    }

    public static boolean isForged(ItemStack stack) {
        return !stack.isEmpty() && stack.has(ModComponents.FORGE_DATA.get());
    }

    @Nullable
    public static ForgeData get(ItemStack stack) {
        return stack.isEmpty() ? null : stack.get(ModComponents.FORGE_DATA.get());
    }

    public static ForgeData getOrEmpty(ItemStack stack) {
        ForgeData data = get(stack);
        return data == null ? ForgeData.DEFAULT : data;
    }

    /** Writes the data back and refreshes max durability derived from rank/marks/cracks. */
    public static void set(ItemStack stack, ForgeData data) {
        if (stack.isEmpty()) {
            return;
        }
        stack.set(ModComponents.FORGE_DATA.get(), data);
        refreshMaxDamage(stack, data);
    }

    /** Initialises forge data on a vanilla weapon the first time it is struck. */
    public static ForgeData create(ItemStack stack, MaterialProfile profile, String forgedBy) {
        int baseMax = new ItemStack(stack.getItem()).getMaxDamage();
        ForgeData data = ForgeData.DEFAULT
                .withBaseMaxDamage(baseMax > 0 ? baseMax : 1)
                .withIdentity(profile.cap(), profile.tier(), forgedBy);
        return data;
    }

    /** Base (unmodified) max durability of the weapon. */
    public static int baseMaxDamage(ItemStack stack, ForgeData data) {
        if (data.baseMaxDamage() > 0) {
            return data.baseMaxDamage();
        }
        int base = new ItemStack(stack.getItem()).getMaxDamage();
        return base > 0 ? base : 1;
    }

    /** Recomputes and applies MAX_DAMAGE from rank, tenacity marks and cracks. */
    public static void refreshMaxDamage(ItemStack stack, ForgeData data) {
        int base = baseMaxDamage(stack, data);
        double multiplier = 1.0D
                + 0.02D * data.rank()
                + 0.10D * data.layers(ForgeMark.TENACITY)
                + 0.25D * data.layers(ForgeMark.MASTER_GUARD);
        multiplier *= 1.0D - 0.10D * data.cracks();
        if (data.hasScar(Scar.MELT)) {
            multiplier *= 0.90D;
        }
        int max = Math.max(1, (int) Math.round(base * multiplier));
        stack.set(DataComponents.MAX_DAMAGE, max);
        if (stack.getDamageValue() >= max) {
            stack.setDamageValue(max - 1);
        }
    }

    /** Percentage bonus damage from rank and damage-oriented marks (0.02 = +2%). */
    public static double damageBonus(ForgeData data) {
        double bonus = 0.02D * data.rank();
        bonus += 0.05D * data.layers(ForgeMark.SHARPNESS);
        bonus += 0.15D * data.layers(ForgeMark.MASTER_EDGE);
        bonus -= 0.05D * data.layers(ForgeMark.SWIFTNESS);
        return bonus;
    }

    public static double attackSpeedBonus(ForgeData data) {
        return 0.05D * data.layers(ForgeMark.SWIFTNESS);
    }

    public static int effectiveCap(ForgeData data, ForgeAnvilTier tier) {
        int materialCap = data.materialCap() > 0 ? data.materialCap() : ForgeData.DEFAULT.materialCap();
        return Math.min(tier.maxRank(), materialCap);
    }

    public static boolean hasEnchantments(ItemStack stack) {
        return EnchantmentHelper.hasAnyEnchantments(stack);
    }

    public static boolean isForgeable(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ModTags.FORGEABLE_WEAPONS) && stack.isDamageableItem();
    }

    public static boolean isWeaponFullDurability(ItemStack stack) {
        return stack.isDamageableItem() && stack.getDamageValue() == 0;
    }

    public static void addCrack(ItemStack stack, ForgeData data, int amount) {
        set(stack, data.withCracks(Mth.clamp(data.cracks() + amount, 0, ForgeData.MAX_CRACKS)));
    }

    public static void removeCrack(ItemStack stack, ForgeData data, int amount) {
        set(stack, data.withCracks(Mth.clamp(data.cracks() - amount, 0, ForgeData.MAX_CRACKS)));
    }

    public static void log(ItemStack stack, ForgeData data, String entry) {
        set(stack, data.withHistory(entry));
    }

    public static List<Component> lineOf(ItemStack stack, ForgeData data) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("tooltip.forgecraft.rank", data.rank(), effectiveCap(data, ForgeAnvilTier.CRUDE)));
        return lines;
    }

    public static String markName(ForgeMark mark, int layers) {
        return Component.translatable(mark.translationKey()).getString() + (layers > 1 ? " " + layers : "");
    }

    public static String scarName(ResourceLocation id) {
        for (Scar scar : Scar.values()) {
            if (scar.id().equals(id)) {
                return Component.translatable(scar.translationKey()).getString();
            }
        }
        return id.getPath();
    }
}
