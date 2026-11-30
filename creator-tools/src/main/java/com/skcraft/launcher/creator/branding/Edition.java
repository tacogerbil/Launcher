package com.skcraft.launcher.creator.branding;

import lombok.Value;

import java.util.ArrayList;
import java.util.List;

/**
 * One launcher edition to build: a style plus whether it is the main one. The main edition keeps the original
 * file names, so bootstraps already installed keep self-updating; the others get the style id as a suffix.
 * Pure naming logic, no I/O.
 */
@Value
public class Edition {

    LauncherStyle style;
    boolean main;

    /** The editions a profile asks for, main first, then the rest in registry order. */
    public static List<Edition> of(BrandingProfile profile) {
        List<Edition> editions = new ArrayList<>();
        editions.add(new Edition(profile.getMainStyle(), true));
        for (LauncherStyle style : LauncherStyle.values()) {
            if (style != profile.getMainStyle() && profile.getStyles().contains(style)) {
                editions.add(new Edition(style, false));
            }
        }
        return editions;
    }

    /** Launcher jar file name, e.g. "Pack.jar" or "Pack-classic.jar". */
    public String launcherJarName(String jarName) {
        return suffixed(jarName, "-") + ".jar";
    }

    /** Bootstrap jar file name, e.g. "Pack-bootstrap.jar" or "Pack-classic-bootstrap.jar". */
    public String bootstrapJarName(String jarName) {
        return suffixed(jarName, "-") + "-bootstrap.jar";
    }

    /** Self-update file name in the upload folder: "latest.json" or "latest-classic.json". */
    public String latestFileName() {
        return main ? "latest.json" : "latest-" + style.getId() + ".json";
    }

    /** File name stem shared by this edition's jars and packages, e.g. "Pack" or "Pack-classic". */
    public String baseName(String jarName) {
        return suffixed(jarName, "-");
    }

    /** Short name used for this edition's home folders, so editions on one PC stay apart. */
    public String homeName(String shortName) {
        return suffixed(shortName, "-");
    }

    private String suffixed(String base, String separator) {
        return main ? base : base + separator + style.getId();
    }
}
