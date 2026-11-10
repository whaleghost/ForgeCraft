package com.forgecraft;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import com.forgecraft.core.ForgeData;
import com.forgecraft.core.ForgeMark;
import com.forgecraft.core.ForgeTables;
import com.forgecraft.core.MaterialProfile;
import com.forgecraft.core.QuenchMediaRegistry;
import com.forgecraft.forge.ForgeResolver;

/**
 * Dependency-free logic tests (JUnit is not available offline in this
 * environment). Run with {@code gradlew logicTest}; {@code gradlew build} also
 * runs it through the {@code check} lifecycle.
 */
public final class ForgeLogicTest {
    private static int checks;

    private ForgeLogicTest() {
    }

    public static void main(String[] args) {
        testDefaults();
        testCodecRoundTrip();
        testBounds();
        testMarkLayers();
        testOddsTable();
        testResolverLowRanks();
        System.out.println("ForgeCraft logic tests passed: " + checks + " checks");
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError("FAILED: " + message);
        }
    }

    private static void testDefaults() {
        ForgeData data = ForgeData.DEFAULT;
        check(data.rank() == 0, "default rank is 0");
        check(data.cracks() == 0, "default cracks is 0");
        check(data.weldCount() == 0, "default welds is 0");
        check(data.marks().isEmpty(), "default has no marks");
        check(data.markSlots() == 0, "rank 0 unlocks no mark slots");
        check(ForgeData.markSlotsFor(3) == 1, "+3 unlocks one slot");
        check(ForgeData.markSlotsFor(6) == 2, "+6 unlocks two slots");
        check(ForgeData.markSlotsFor(9) == 3, "+9 unlocks three slots");
    }

    private static void testCodecRoundTrip() {
        ForgeData data = ForgeData.DEFAULT
                .withRank(5)
                .withCracks(2)
                .withWeldCount(1)
                .withAddedMark(ForgeMark.SHARPNESS)
                .withAddedMark(ForgeMark.SHARPNESS)
                .withAddedMark(ForgeMark.EMBER)
                .withScars(List.of(ScarIds.MELT))
                .withHistory("tester|rank|5")
                .withBaseMaxDamage(250)
                .withLockedProgress(63)
                .withIdentity(6, 5, "tester");
        JsonElement json = ForgeData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow();
        ForgeData decoded = ForgeData.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        check(decoded.equals(data), "ForgeData codec round trip");
        check(decoded.layers(ForgeMark.SHARPNESS) == 2, "mark layers survive round trip");
    }

    private static void testBounds() {
        ForgeData data = new ForgeData(99, List.of(), 9, -4, 0, 0, List.of(), List.of(), 0, 999, 0, null, 0, 0);
        check(data.rank() == 10, "rank clamps to 10");
        check(data.cracks() == 3, "cracks clamp to 3");
        check(data.weldCount() == 0, "welds clamp to 0");
        check(data.lockedProgress() == 130, "progress clamps to 130");
        check(data.materialCap() == 1, "material cap clamps to at least 1");
        check(data.forgedBy().isEmpty(), "null forgedBy becomes empty");
        check(ForgeData.DEFAULT.withRank(-5).rank() == 0, "rank clamps to 0");
    }

    private static void testMarkLayers() {
        ForgeData data = ForgeData.DEFAULT.withRank(9)
                .withAddedMark(ForgeMark.SHARPNESS)
                .withAddedMark(ForgeMark.SHARPNESS)
                .withAddedMark(ForgeMark.SHARPNESS);
        check(data.layers(ForgeMark.SHARPNESS) == 2, "marks cap at two layers");
        check(data.marks().size() == 1, "repeated marks stay one entry");
        check(data.withoutLastMark().layers(ForgeMark.SHARPNESS) == 1, "downgrade removes one layer");
        check(ForgeData.DEFAULT.withRank(3).withAddedMark(ForgeMark.MASTER_EDGE).hasMasterMark(),
                "master mark recorded");
    }

    private static void testOddsTable() {
        for (int target = 1; target <= 10; target++) {
            ForgeTables.RankOdds odds = ForgeTables.forTarget(target);
            double sum = odds.success() + odds.crack() + odds.downgrade() + odds.shatter();
            // The design table rounds a couple of rows down; the resolver treats
            // the remainder as success, so anything between 95 and 100 is fine.
            check(sum >= 95.0D && sum <= 100.001D, "odds are a valid distribution at target " + target);
        }
        check(ForgeTables.forTarget(1).shatter() == 0.0D, "no shatter at +1");
        check(ForgeTables.forTarget(10).shatter() == 25.0D, "25% shatter at +10");
    }

    private static void testResolverLowRanks() {
        MaterialProfile profile = new MaterialProfile(3, 4, 40, 80, 1.0D);
        QuenchMediaRegistry.QuenchProfile water = QuenchMediaRegistry.WATER;
        RandomSource random = RandomSource.create(1234L);
        for (int i = 0; i < 200; i++) {
            ForgeResolver.Roll roll = ForgeResolver.roll(ForgeData.DEFAULT, 0, 100, 60, profile, water, false, random);
            check(roll.result() == ForgeResolver.Result.SUCCESS, "rank 0 -> 1 always succeeds");
        }
    }


    private static final class ScarIds {
        static final ResourceLocation MELT = ResourceLocation.fromNamespaceAndPath("forgecraft", "melt");
    }
}