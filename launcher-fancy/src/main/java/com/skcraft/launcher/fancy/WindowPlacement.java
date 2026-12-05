package com.skcraft.launcher.fancy;

import java.awt.Dimension;
import java.awt.Rectangle;
import java.util.List;

/**
 * Pure rules for Fancy window sizing and fullscreen startup: auto-fullscreen on small screens and
 * validating saved windowed bounds against the currently connected monitors.
 */
public final class WindowPlacement {

    /** Maximum logical screen width that triggers first-run auto-fullscreen (e.g. Steam Deck, ROG Ally at 150%). */
    public static final int AUTO_FULLSCREEN_MAX_WIDTH = 1280;
    /** Maximum logical screen height that triggers first-run auto-fullscreen. */
    public static final int AUTO_FULLSCREEN_MAX_HEIGHT = 800;

    private static final int MIN_VISIBLE_WIDTH = 100;
    private static final int MIN_VISIBLE_HEIGHT = 60;
    private static final int MIN_VALID_WIDTH = 320;
    private static final int MIN_VALID_HEIGHT = 200;

    private WindowPlacement() {
    }

    /**
     * Whether a screen of the given logical bounds should start in fullscreen on first run
     * (when the user has not saved an explicit fullscreen choice yet).
     */
    public static boolean shouldAutoFullscreen(Rectangle screenBounds) {
        return screenBounds != null
                && screenBounds.width > 0
                && screenBounds.height > 0
                && screenBounds.width <= AUTO_FULLSCREEN_MAX_WIDTH
                && screenBounds.height <= AUTO_FULLSCREEN_MAX_HEIGHT;
    }

    /**
     * Resolves whether to start fullscreen: an explicit saved choice always wins; otherwise the small-screen rule applies.
     */
    public static boolean resolveFullscreen(Boolean savedChoice, Rectangle screenBounds) {
        return savedChoice != null ? savedChoice : shouldAutoFullscreen(screenBounds);
    }

    /**
     * Whether the saved windowed bounds have sensible dimensions and overlap at least one active screen enough
     * to remain reachable.
     */
    public static boolean isOnAnyScreen(Rectangle bounds, List<Rectangle> screens) {
        if (bounds == null || screens == null || screens.isEmpty()) {
            return false;
        }
        if (bounds.width < MIN_VALID_WIDTH || bounds.height < MIN_VALID_HEIGHT) {
            return false;
        }
        int neededW = Math.min(MIN_VISIBLE_WIDTH, bounds.width);
        int neededH = Math.min(MIN_VISIBLE_HEIGHT, bounds.height);
        for (Rectangle screen : screens) {
            if (screen == null || screen.isEmpty()) {
                continue;
            }
            Rectangle overlap = bounds.intersection(screen);
            if (!overlap.isEmpty() && overlap.width >= neededW && overlap.height >= neededH) {
                return true;
            }
        }
        return false;
    }

    /** Computes default centred windowed bounds within the usable area, clamped between minimum and preferred. */
    public static Rectangle defaultCentredBounds(Rectangle usable, Dimension minimum, Dimension preferred) {
        int w = Math.max(minimum.width, Math.min(preferred.width, usable.width));
        int h = Math.max(minimum.height, Math.min(preferred.height, usable.height));
        int x = usable.x + (usable.width - w) / 2;
        int y = usable.y + (usable.height - h) / 2;
        return new Rectangle(x, y, w, h);
    }
}
