package com.forgecraft.forging;

/**
 * 火色：绝对温度对应的颜色。炉门的尺子、砧上那件钢的红热，都从这里取，
 * 免得两处各写一套色表、慢慢走散。
 *
 * <p>颜色是连续的，不切硬边：硬边会在边界上跳一下，反而看不清“还差一点点”。
 * 名字只有七个（暗红、樱桃红、橙红、橙黄、黄白、白、耀白），
 * 颜色能分出几十度——名字是给文档用的，颜色是给眼睛用的。
 *
 * <p>500 度以下不发光。金属要 525 度上下才开始见红（Draper 点），
 * 所以冷铁就是铁的灰，不该被染成暗红。
 */
public final class HeatColor {
    /** 色标：温度与颜色一一对应，中间线性插值。起点就是砖炉那把尺子用的几个色。 */
    private static final int[] TEMPERATURES = {100, 300, 500, 700, 800, 900, 1050, 1250, 1450, 1700};
    private static final int[] COLORS = {
            0x3A1A12, 0x4A2014, 0x5E2616, 0x742414, 0x9C2E18,
            0xC9451C, 0xF08A24, 0xFFC24A, 0xFFF0C0, 0xFFFFFF};

    /** 见红的最低温度；低于它一律不发光。 */
    public static final int GLOW_START = 500;
    /** 到这个温度亮度封顶，再热只是更白。 */
    private static final int GLOW_FULL = 1450;

    private HeatColor() {
    }

    /** 温度 → 颜色（带不透明 alpha）。低于 100 与高于 1700 都取端点色。 */
    public static int argb(int temperature) {
        int last = TEMPERATURES.length - 1;
        if (temperature <= TEMPERATURES[0]) {
            return COLORS[0] | 0xFF000000;
        }
        if (temperature >= TEMPERATURES[last]) {
            return COLORS[last] | 0xFF000000;
        }
        for (int i = 1; i <= last; i++) {
            if (temperature <= TEMPERATURES[i]) {
                int lo = TEMPERATURES[i - 1];
                int hi = TEMPERATURES[i];
                return lerp(COLORS[i - 1], COLORS[i], (temperature - lo) / (float) (hi - lo)) | 0xFF000000;
            }
        }
        return COLORS[last] | 0xFF000000;
    }

    /**
     * 件红热时给渲染用的调色：色相从色标取，亮度另算，免得高温只是“橙了一点”。
     *
     * <p>三个分量都可以大于 1——乘到贴图上会溢出成白，这正是白热的观感，
     * 也正好让高温的件失去细节。
     *
     * @return {r, g, b}；不该发光时给 {@code null}，调用方照常画原色。
     */
    public static float[] glow(int temperature) {
        if (temperature < GLOW_START) {
            return null;
        }
        int color = argb(temperature);
        float r = (color >> 16 & 0xFF) / 255.0F;
        float g = (color >> 8 & 0xFF) / 255.0F;
        float b = (color & 0xFF) / 255.0F;
        float max = Math.max(r, Math.max(g, b));
        if (max <= 0.0F) {
            return null;
        }
        // 加成不能给猛：乘到 2 以上，最亮的通道先夹死，1050 与 1250 会变成同一个黄，
        // 玩家就分不出“该打了”和“快过烧了”。留 1.0–1.45，色相还能一路走到白。
        float intensity = 1.0F + 0.45F * clamp01((temperature - GLOW_START) / (float) (GLOW_FULL - GLOW_START));
        return new float[]{r / max * intensity, g / max * intensity, b / max * intensity};
    }

    private static int lerp(int from, int to, float f) {
        float k = clamp01(f);
        int r = Math.round(((from >> 16 & 0xFF) + ((to >> 16 & 0xFF) - (from >> 16 & 0xFF)) * k));
        int g = Math.round(((from >> 8 & 0xFF) + ((to >> 8 & 0xFF) - (from >> 8 & 0xFF)) * k));
        int b = Math.round(((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * k));
        return (r << 16) | (g << 8) | b;
    }

    private static float clamp01(float value) {
        return value < 0.0F ? 0.0F : Math.min(value, 1.0F);
    }
}
