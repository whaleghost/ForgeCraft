package com.forgecraft.forge;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import com.forgecraft.core.ForgeMark;

/**
 * Per-anvil transient working state: temperature, rhythm and the pending mark
 * choice. Progress and the weapon itself live on the item.
 */
public final class ForgeSession {
    public enum State {
        IDLE,
        MARK_SELECT
    }

    private State state = State.IDLE;
    private int heat;
    private int quality;
    private int combo;
    private int marker;
    private int markerDir = 1;
    private int lastStrikeTick = -1000;
    private int strikeCenter = 50;
    private final List<ForgeMark> choices = new ArrayList<>();
    private int resultCode;
    private int markRank;

    public State state() {
        return this.state;
    }

    public boolean isSelectingMark() {
        return this.state == State.MARK_SELECT;
    }

    public int heat() {
        return this.heat;
    }

    public int quality() {
        return this.quality;
    }

    public int combo() {
        return this.combo;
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

    public List<ForgeMark> choices() {
        return this.choices;
    }

    public int resultCode() {
        return this.resultCode;
    }

    public int markRank() {
        return this.markRank;
    }

    public void setState(State state) {
        this.state = state;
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

    public int nextCombo() {
        this.combo = Math.min(3, this.combo + 1);
        return this.combo;
    }

    public void breakCombo() {
        this.combo = 0;
    }

    public void markStrike(int tick) {
        this.lastStrikeTick = tick;
    }

    public void newCenter(int center) {
        this.strikeCenter = center;
    }

    public void setResultCode(int code) {
        this.resultCode = code;
    }

    /** Called after a quench: the metal is cold again and the rhythm is lost. */
    public void coolDown() {
        this.heat = 0;
        this.quality = 0;
        this.combo = 0;
    }

    public void beginMarkSelect(List<ForgeMark> markChoices, int rank) {
        this.state = State.MARK_SELECT;
        this.choices.clear();
        this.choices.addAll(markChoices);
        this.markRank = rank;
        this.coolDown();
    }

    public void finishMarkSelect() {
        this.state = State.IDLE;
        this.choices.clear();
        this.coolDown();
    }

    @Nullable
    public ForgeMark choice(int index) {
        return index >= 0 && index < this.choices.size() ? this.choices.get(index) : null;
    }
}
