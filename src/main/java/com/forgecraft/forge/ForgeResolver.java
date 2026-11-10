package com.forgecraft.forge;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import com.forgecraft.core.ForgeData;
import com.forgecraft.core.ForgeTables;
import com.forgecraft.core.MaterialProfile;
import com.forgecraft.core.QuenchMediaRegistry;
import com.forgecraft.core.ShatterCause;

/**
 * Pure probability math for the quench resolution. Kept free of world access so
 * it can be unit tested.
 */
public final class ForgeResolver {
    private ForgeResolver() {
    }

    public enum Result {
        LOCKED,
        SUCCESS,
        CRACK,
        DOWNGRADE,
        SHATTER
    }

    public record Roll(Result result, ShatterCause cause, double successChance, double shatterChance) {
    }

    public static Roll roll(ForgeData data, int quality, int progress, int heat, MaterialProfile profile,
                            QuenchMediaRegistry.QuenchProfile quench, boolean overheat, RandomSource random) {
        ForgeTables.RankOdds odds = ForgeTables.forTarget(Math.min(ForgeData.MAX_RANK, data.rank() + 1));

        double successBonus = Math.min(30.0D, quality * 0.3D);
        if (progress > 100) {
            successBonus += Math.min(6.0D, (progress - 100) / 5.0D);
        }
        boolean cold = heat < profile.heatMin();
        if (cold) {
            successBonus -= 10.0D;
        }
        successBonus += quench.success() * 100.0D;

        double factor = Mth.clamp((100.0D - successBonus) / 100.0D, 0.0D, 2.0D);

        double pShatter = Math.max(0.0D, odds.shatter() * factor - Math.min(5.0D, quality * 0.05D))
                + quench.shatter() * 100.0D;
        double pCrack = Math.max(0.0D, odds.crack() * factor + quench.crack() * 100.0D);
        if (overheat) {
            pCrack += 10.0D;
            pShatter += 5.0D;
        }
        double pDowngrade = Math.max(0.0D, odds.downgrade() * factor);

        double roll = random.nextDouble() * 100.0D;
        double pSuccess = Math.max(0.0D, 100.0D - pShatter - pCrack - pDowngrade);

        if (roll < pShatter) {
            ShatterCause cause = overheat ? ShatterCause.OVERHEAT
                    : (data.cracks() >= ForgeData.MAX_CRACKS ? ShatterCause.CRACK : ShatterCause.QUENCH);
            return new Roll(Result.SHATTER, cause, pSuccess, pShatter);
        }
        if (roll < pShatter + pCrack) {
            if (data.cracks() >= ForgeData.MAX_CRACKS) {
                return new Roll(Result.SHATTER, ShatterCause.CRACK, pSuccess, pShatter);
            }
            return new Roll(Result.CRACK, ShatterCause.CRACK, pSuccess, pShatter);
        }
        if (roll < pShatter + pCrack + pDowngrade) {
            if (data.rank() <= 0) {
                return new Roll(Result.CRACK, ShatterCause.CRACK, pSuccess, pShatter);
            }
            return new Roll(Result.DOWNGRADE, ShatterCause.QUENCH, pSuccess, pShatter);
        }
        return new Roll(Result.SUCCESS, ShatterCause.QUENCH, pSuccess, pShatter);
    }
}
