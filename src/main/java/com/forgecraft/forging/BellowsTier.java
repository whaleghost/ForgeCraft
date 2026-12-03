package com.forgecraft.forging;

/**
 * 风箱的档位：能往上顶多少（{@link #maxBoost()}）、能顶到多高（{@link #maxTemperature()}）。
 *
 * <p>第一档是手鼓（docs/工具.md §3.1：皮囊，煤的底温 900，满风顶到 1000）。
 * 双室木箱与水轮接进来时在这里加一行，炉子不认得具体是哪种风箱，
 * 只按传进来的档位限风压与天花板。
 */
public enum BellowsTier {
    /** 手鼓：满风 +100 °C，天花板 1000 °C。 */
    HAND_DRUM(100, 1000);

    private final int maxBoost;
    private final int maxTemperature;

    BellowsTier(int maxBoost, int maxTemperature) {
        this.maxBoost = maxBoost;
        this.maxTemperature = maxTemperature;
    }

    /** 一直鼓风时最多能把炉温往上顶多少。 */
    public int maxBoost() {
        return maxBoost;
    }

    /** 这一档风箱能顶到的炉温上限；燃料底温已经高过它时，以燃料底温为准。 */
    public int maxTemperature() {
        return maxTemperature;
    }
}
