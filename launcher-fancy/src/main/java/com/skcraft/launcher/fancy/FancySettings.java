package com.skcraft.launcher.fancy;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.awt.Rectangle;

/**
 * Saved UI choices for the Fancy launcher, stored in {@code fancy-settings.json} so Classic's strict
 * {@code config.json} stays untouched.
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class FancySettings {

    /** Explicit fullscreen choice, or {@code null} to use the small-screen auto rule on first run. */
    private Boolean fullscreen;
    /** Whether the ActionBar "Download modpack updates" toggle is enabled. */
    private boolean downloadUpdates = true;
    /** Last selected pack's instance name, restored on startup if that pack still exists. */
    private String selectedPack;
    /** Saved windowed-mode bounds; any null field means use the default centred size. */
    private Integer x;
    private Integer y;
    private Integer width;
    private Integer height;

    /** Returns the saved windowed bounds if all four coordinates are present, otherwise {@code null}. */
    @JsonIgnore
    public Rectangle getWindowBounds() {
        if (x == null || y == null || width == null || height == null) {
            return null;
        }
        return new Rectangle(x, y, width, height);
    }

    /** Stores windowed bounds (or clears them when {@code null}). */
    @JsonIgnore
    public void setWindowBounds(Rectangle bounds) {
        if (bounds == null) {
            x = null;
            y = null;
            width = null;
            height = null;
        } else {
            x = bounds.x;
            y = bounds.y;
            width = bounds.width;
            height = bounds.height;
        }
    }
}
