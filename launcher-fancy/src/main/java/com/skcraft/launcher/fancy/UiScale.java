package com.skcraft.launcher.fancy;

/** Pure: one scale factor derived from window height, so the UI reads well from a handheld to a big monitor. */
public final class UiScale {

    /** Window height at which the scale is 1.0 (a 1280x800 handheld). */
    public static final int REFERENCE_HEIGHT = 800;

    private static final double MIN = 0.8;
    private static final double MAX = 2.4;

    private UiScale() {
    }

    /** The scale for a window of the given height, kept within sensible limits. */
    public static double forHeight(int height) {
        return Math.max(MIN, Math.min(MAX, height / (double) REFERENCE_HEIGHT));
    }

    /** A reference-size pixel value converted to this scale. */
    public static int px(double base, double scale) {
        return (int) Math.round(base * scale);
    }
}
