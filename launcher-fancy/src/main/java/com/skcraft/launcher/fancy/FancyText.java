package com.skcraft.launcher.fancy;

import com.skcraft.launcher.util.SharedLocale;

/** Looks up Fancy-only strings in the launcher's language file, with an English fallback when the key is missing. */
public final class FancyText {

    private FancyText() {
    }

    /**
     * Translates a key.
     *
     * @param key the language key
     * @param fallback English text used if the key (or the whole bundle) is unavailable
     */
    public static String tr(String key, String fallback) {
        String text = SharedLocale.tr(key);
        return text.startsWith("${") ? fallback : text;
    }
}
