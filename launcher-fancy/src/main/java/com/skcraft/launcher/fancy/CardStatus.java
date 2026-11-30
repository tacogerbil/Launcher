package com.skcraft.launcher.fancy;

import com.skcraft.launcher.Instance;

/** The status line shown on a pack card. Pure apart from the label lookup. */
public enum CardStatus {
    INSTALLED("fancy.status.installed", "Installed", false),
    UPDATE_AVAILABLE("fancy.status.update", "Update available", false),
    NOT_INSTALLED("fancy.status.notInstalled", "Not installed", true);

    private final String key;
    private final String fallback;
    private final boolean greyscale;

    CardStatus(String key, String fallback, boolean greyscale) {
        this.key = key;
        this.fallback = fallback;
        this.greyscale = greyscale;
    }

    /** Works out the status of an instance: not installed beats update pending beats installed. */
    public static CardStatus of(Instance instance) {
        if (!instance.isInstalled()) {
            return NOT_INSTALLED;
        }
        return instance.isUpdatePending() ? UPDATE_AVAILABLE : INSTALLED;
    }

    /** The text for the card. */
    public String label() {
        return FancyText.tr(key, fallback);
    }

    /** Whether the card picture is drawn in greyscale. */
    public boolean isGreyscale() {
        return greyscale;
    }
}
