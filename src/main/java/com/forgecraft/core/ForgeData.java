package com.forgecraft.core;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Everything the forge remembers about a weapon.
 *
 * <p>Data component {@code forgecraft:forge_data} - its presence is what makes an
 * item "forged".</p>
 */
public record ForgeData(
        int rank,
        List<MarkEntry> marks,
        int cracks,
        int weldCount,
        int lineagePeak,
        int rebirths,
        List<ResourceLocation> scars,
        List<String> history,
        int baseMaxDamage,
        int lockedProgress,
        int forgeCount,
        String forgedBy,
        int materialCap,
        int materialTier) {

    public static final int MAX_RANK = 10;
    public static final int MAX_CRACKS = 3;
    public static final int MAX_WELDS = 2;
    public static final int MAX_HISTORY = 16;
    public static final int MAX_PROGRESS = 130;

    public static final ForgeData DEFAULT = new ForgeData(
            0, List.of(), 0, 0, 0, 0, List.of(), List.of(), 0, 0, 0, "", 3, 2);

    public static final Codec<ForgeData> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.INT.optionalFieldOf("rank", 0).forGetter(ForgeData::rank),
            MarkEntry.CODEC.listOf().optionalFieldOf("marks", List.of()).forGetter(ForgeData::marks),
            Codec.INT.optionalFieldOf("cracks", 0).forGetter(ForgeData::cracks),
            Codec.INT.optionalFieldOf("weld_count", 0).forGetter(ForgeData::weldCount),
            Codec.INT.optionalFieldOf("lineage_peak", 0).forGetter(ForgeData::lineagePeak),
            Codec.INT.optionalFieldOf("rebirths", 0).forGetter(ForgeData::rebirths),
            ResourceLocation.CODEC.listOf().optionalFieldOf("scars", List.of()).forGetter(ForgeData::scars),
            Codec.STRING.listOf().optionalFieldOf("history", List.of()).forGetter(ForgeData::history),
            Codec.INT.optionalFieldOf("base_max_damage", 0).forGetter(ForgeData::baseMaxDamage),
            Codec.INT.optionalFieldOf("locked_progress", 0).forGetter(ForgeData::lockedProgress),
            Codec.INT.optionalFieldOf("forge_count", 0).forGetter(ForgeData::forgeCount),
            Codec.STRING.optionalFieldOf("forged_by", "").forGetter(ForgeData::forgedBy),
            Codec.INT.optionalFieldOf("material_cap", 3).forGetter(ForgeData::materialCap),
            Codec.INT.optionalFieldOf("material_tier", 2).forGetter(ForgeData::materialTier)
    ).apply(inst, ForgeData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, ForgeData> STREAM_CODEC =
            ByteBufCodecs.fromCodecWithRegistries(CODEC);

    public ForgeData {
        rank = Mth.clamp(rank, 0, MAX_RANK);
        cracks = Mth.clamp(cracks, 0, MAX_CRACKS);
        weldCount = Mth.clamp(weldCount, 0, MAX_WELDS);
        lockedProgress = Mth.clamp(lockedProgress, 0, MAX_PROGRESS);
        materialCap = Mth.clamp(materialCap, 1, MAX_RANK);
        materialTier = Math.max(0, materialTier);
        lineagePeak = Math.max(lineagePeak, rank);
        forgedBy = forgedBy == null ? "" : forgedBy;
        marks = List.copyOf(marks);
        scars = List.copyOf(scars);
        history = List.copyOf(history);
    }

    // ------------------------------------------------------------------
    // Marks
    // ------------------------------------------------------------------

    public int layers(ForgeMark mark) {
        int total = 0;
        for (MarkEntry entry : this.marks) {
            if (entry.id().equals(mark.id())) {
                total += entry.layers();
            }
        }
        return Math.min(total, mark.maxLayers());
    }

    public boolean has(ForgeMark mark) {
        return layers(mark) > 0;
    }

    public boolean hasMasterMark() {
        for (MarkEntry entry : this.marks) {
            ForgeMark mark = ForgeMark.byId(entry.id());
            if (mark != null && mark.isMaster()) {
                return true;
            }
        }
        return false;
    }

    /** Number of mark slots unlocked by the current rank (+3/+6/+9). */
    public int markSlots() {
        return markSlotsFor(this.rank);
    }

    public static int markSlotsFor(int rank) {
        if (rank >= 9) {
            return 3;
        }
        if (rank >= 6) {
            return 2;
        }
        if (rank >= 3) {
            return 1;
        }
        return 0;
    }

    // ------------------------------------------------------------------
    // Scars
    // ------------------------------------------------------------------

    public boolean hasScar(Scar scar) {
        return this.scars.contains(scar.id());
    }

    // ------------------------------------------------------------------
    // Mutators (immutable copies)
    // ------------------------------------------------------------------

    public ForgeData withRank(int newRank) {
        return new ForgeData(newRank, this.marks, this.cracks, this.weldCount, Math.max(this.lineagePeak, newRank),
                this.rebirths, this.scars, this.history, this.baseMaxDamage, this.lockedProgress, this.forgeCount,
                this.forgedBy, this.materialCap, this.materialTier);
    }

    public ForgeData withMarks(List<MarkEntry> newMarks) {
        return new ForgeData(this.rank, newMarks, this.cracks, this.weldCount, this.lineagePeak, this.rebirths,
                this.scars, this.history, this.baseMaxDamage, this.lockedProgress, this.forgeCount, this.forgedBy,
                this.materialCap, this.materialTier);
    }

    public ForgeData withAddedMark(ForgeMark mark) {
        List<MarkEntry> updated = new ArrayList<>(this.marks);
        for (int i = 0; i < updated.size(); i++) {
            MarkEntry entry = updated.get(i);
            if (entry.id().equals(mark.id())) {
                if (entry.layers() < mark.maxLayers()) {
                    updated.set(i, entry.withLayers(entry.layers() + 1));
                    return withMarks(updated);
                }
                // Already at the layer cap: the pick is wasted rather than stacking a copy.
                return this;
            }
        }
        updated.add(new MarkEntry(mark.id(), 1));
        return withMarks(updated);
    }

    /** Drops the most recently gained layer, used when a weapon downgrades. */
    public ForgeData withoutLastMark() {
        if (this.marks.isEmpty()) {
            return this;
        }
        List<MarkEntry> updated = new ArrayList<>(this.marks);
        int last = updated.size() - 1;
        MarkEntry entry = updated.get(last);
        if (entry.layers() > 1) {
            updated.set(last, entry.withLayers(entry.layers() - 1));
        } else {
            updated.remove(last);
        }
        return withMarks(updated);
    }

    public ForgeData withCracks(int newCracks) {
        return new ForgeData(this.rank, this.marks, newCracks, this.weldCount, this.lineagePeak, this.rebirths,
                this.scars, this.history, this.baseMaxDamage, this.lockedProgress, this.forgeCount, this.forgedBy,
                this.materialCap, this.materialTier);
    }

    public ForgeData withWeldCount(int newWeldCount) {
        return new ForgeData(this.rank, this.marks, this.cracks, newWeldCount, this.lineagePeak, this.rebirths,
                this.scars, this.history, this.baseMaxDamage, this.lockedProgress, this.forgeCount, this.forgedBy,
                this.materialCap, this.materialTier);
    }

    public ForgeData withScars(List<ResourceLocation> newScars) {
        return new ForgeData(this.rank, this.marks, this.cracks, this.weldCount, this.lineagePeak, this.rebirths,
                newScars, this.history, this.baseMaxDamage, this.lockedProgress, this.forgeCount, this.forgedBy,
                this.materialCap, this.materialTier);
    }

    public ForgeData withHistory(String entry) {
        List<String> updated = new ArrayList<>(this.history);
        updated.add(entry);
        while (updated.size() > MAX_HISTORY) {
            updated.remove(0);
        }
        return new ForgeData(this.rank, this.marks, this.cracks, this.weldCount, this.lineagePeak, this.rebirths,
                this.scars, updated, this.baseMaxDamage, this.lockedProgress, this.forgeCount, this.forgedBy,
                this.materialCap, this.materialTier);
    }

    public ForgeData withBaseMaxDamage(int newBase) {
        return new ForgeData(this.rank, this.marks, this.cracks, this.weldCount, this.lineagePeak, this.rebirths,
                this.scars, this.history, newBase, this.lockedProgress, this.forgeCount, this.forgedBy,
                this.materialCap, this.materialTier);
    }

    public ForgeData withLockedProgress(int progress) {
        return new ForgeData(this.rank, this.marks, this.cracks, this.weldCount, this.lineagePeak, this.rebirths,
                this.scars, this.history, this.baseMaxDamage, progress, this.forgeCount, this.forgedBy,
                this.materialCap, this.materialTier);
    }

    public ForgeData withForgeCount(int count) {
        return new ForgeData(this.rank, this.marks, this.cracks, this.weldCount, this.lineagePeak, this.rebirths,
                this.scars, this.history, this.baseMaxDamage, this.lockedProgress, count, this.forgedBy,
                this.materialCap, this.materialTier);
    }

    public ForgeData withIdentity(int materialCap, int materialTier, String forgedBy) {
        return new ForgeData(this.rank, this.marks, this.cracks, this.weldCount, this.lineagePeak, this.rebirths,
                this.scars, this.history, this.baseMaxDamage, this.lockedProgress, this.forgeCount, forgedBy,
                materialCap, materialTier);
    }

    public ForgeData withLineage(int peak, int newRebirths) {
        return new ForgeData(this.rank, this.marks, this.cracks, this.weldCount, peak, newRebirths,
                this.scars, this.history, this.baseMaxDamage, this.lockedProgress, this.forgeCount, this.forgedBy,
                this.materialCap, this.materialTier);
    }
}
