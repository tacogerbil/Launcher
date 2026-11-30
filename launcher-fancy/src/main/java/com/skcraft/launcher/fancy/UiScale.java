package com.skcraft.launcher.fancy;

/** Pure: one scale factor derived from window height, so the UI reads well from a handheld to a big monitor. */
public final class UiScale {

    /** Window height at which the scale is 1.0 (a 1280x800 handheld). */
    public static final int REFERENCE_HEIGHT = 800;
    /** Window width at which the scale is 1.0. */
    public static final int REFERENCE_WIDTH = 1280;

    private static final double MIN = 0.65;
    private static final double MAX = 2.4;

    private UiScale() {
    }

    /** The scale for a window of the given height, kept within sensible limits. */
    public static double forHeight(int height) {
        return Math.max(MIN, Math.min(MAX, height / (double) REFERENCE_HEIGHT));
    }

    /** The scale for a window of the given size: whichever of width or height is tighter, so the bar always fits. */
    public static double forSize(int width, int height) {
        return Math.min(forHeight(height), Math.max(MIN, Math.min(MAX, width / (double) REFERENCE_WIDTH)));
    }

    /** A reference-size pixel value converted to this scale. */
    public static int px(double base, double scale) {
        return (int) Math.round(base * scale);
    }
}
