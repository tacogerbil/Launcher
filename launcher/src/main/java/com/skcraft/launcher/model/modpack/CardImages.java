package com.skcraft.launcher.model.modpack;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * The one rule for where a pack's card picture lives on the web server: the folder of {@code packages.json} plus
 * {@code cards/<key>.png}. The launcher and Creator Tools both use this class, so they always agree.
 */
public final class CardImages {

    private static final Pattern UNSAFE = Pattern.compile("[^a-z0-9._-]");

    private CardImages() {
    }

    /**
     * The file-name key of a pack: its name lowercased, every character outside {@code [a-z0-9._-]} replaced by '-'.
     *
     * @param packName the pack name (the manifest name)
     * @return the key
     */
    public static String key(String packName) {
        return UNSAFE.matcher(packName.toLowerCase(Locale.ROOT)).replaceAll("-");
    }

    /**
     * The path of the card relative to the folder that holds {@code packages.json}.
     *
     * @param packName the pack name (the manifest name)
     * @return {@code cards/<key>.png}
     */
    public static String relativePath(String packName) {
        return "cards/" + key(packName) + ".png";
    }
}
