package com.forgecraft.forge;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import com.forgecraft.core.ForgeMark;
import com.forgecraft.core.QuenchMediaRegistry;

/**
 * Transient state of one forging session on an anvil. Only the anvil block entity
 * owns one, and only the server mutates it.
 */
public final class ForgeSession {
    public enum State {
        IDLE,
        FORGING,
        MARK_SELECT
    }

    private State state = State.IDLE;
    private int heat;
    private int progress;
    private int quality;
    private int combo;
    private int strikes;
    private int maxHeat = 80;
    private double heatGain = 1.0D;
    private int marker;
    private int markerDir = 1;
    private int lastStrikeTick = -1000;
    private int strikeCenter = 50;
    private QuenchMediaRegistry.QuenchProfile quench = QuenchMediaRegistry.WATER;
    private final List<ForgeMark> choices = new ArrayList<>();
    private int resultCode;
    private int markRank;

    public State state() {
        return this.state;
    }

    public boolean isForging() {
        return this.state == State.FORGING;
    }

    public boolean isSelectingMark() {
        return this.state == State.MARK_SELECT;
    }

    public int heat() {
        return this.heat;
    }

    public int progress() {
        return this.progress;
    }

    public int quality() {
        return this.quality;
    }

    public int combo() {
        return this.combo;
    }

    public int strikes() {
        return this.strikes;
    }

    public int maxHeat() {
        return this.maxHeat;
    }

    public int marker() {
        return this.marker;
    }

    public int strikeCenter() {
        return this.strikeCenter;
    }

    public int lastStrikeTick() {
        return this.lastStrikeTick;
    }

    public QuenchMediaRegistry.QuenchProfile quench() {
        return this.quench;
    }

    public List<ForgeMark> choices() {
        return this.choices;
    }

    public int resultCode() {
        return this.resultCode;
    }

    public int markRank() {
        return this.markRank;
    }

    public void start(int maxHeat, double heatGain, QuenchMediaRegistry.QuenchProfile quench, int lockedProgress, int center) {
        this.state = State.FORGING;
        this.heat = 20;
        this.progress = Mth.clamp(lockedProgress, 0, 129);
        this.quality = 0;
        this.combo = 0;
        this.strikes = 0;
        this.maxHeat = maxHeat;
        this.heatGain = heatGain;
        this.quench = quench;
        this.marker = 0;
        this.markerDir = 1;
        this.lastStrikeTick = -1000;
        this.strikeCenter = center;
        this.choices.clear();
        this.resultCode = 1;
    }

    public void reset() {
        this.state = State.IDLE;
        this.heat = 0;
        this.progress = 0;
        this.quality = 0;
        this.combo = 0;
        this.strikes = 0;
        this.marker = 0;
        this.markerDir = 1;
        this.choices.clear();
    }

    public void advanceMarker() {
        this.marker += this.markerDir * 2;
        if (this.marker >= 100) {
            this.marker = 98;
            this.markerDir = -1;
        } else if (this.marker <= 0) {
            this.marker = 2;
            this.markerDir = 1;
        }
    }

    public void setHeat(int heat) {
        this.heat = Mth.clamp(heat, 0, 100);
    }

    public void addHeat(int amount) {
        this.setHeat(this.heat + amount);
    }

    public void addQuality(int amount) {
        this.quality = Mth.clamp(this.quality + amount, 0, 100);
    }

    public void addProgress(int amount) {
        this.progress = Math.min(130, this.progress + amount);
    }

    public int nextCombo() {
        this.combo = Math.min(3, this.combo + 1);
        return this.combo;
    }

    public void breakCombo() {
        this.combo = 0;
    }

    public void strike() {
        this.strikes++;
        this.lastStrikeTick = 0;
    }

    public void setLastStrikeTick(int tick) {
        this.lastStrikeTick = tick;
    }

    public void newCenter(int center) {
        this.strikeCenter = center;
    }

    public void setResultCode(int code) {
        this.resultCode = code;
    }

    public void beginMarkSelect(List<ForgeMark> markChoices, int rank) {
        this.state = State.MARK_SELECT;
        this.choices.clear();
        this.choices.addAll(markChoices);
        this.markRank = rank;
        this.heat = 0;
        this.progress = 0;
        this.quality = 0;
        this.combo = 0;
    }

    @Nullable
    public ForgeMark choice(int index) {
        return index >= 0 && index < this.choices.size() ? this.choices.get(index) : null;
    }

    public double heatGain() {
        return this.heatGain;
    }
}
