package com.skcraft.launcher.creator.branding;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The launcher styles "Build Launcher" can produce. This is the one place to edit to add a style: give it an id,
 * a label, the bundled template resource, the bootstrap's launcher class and the image slots it supports (and add
 * the matching Gradle copy in creator-tools/build.gradle).
 */
public enum LauncherStyle {

    /** The decorated launcher (launcher-fancy). The default. */
    FANCY("fancy", "Fancy", "launcher-fancy.bin", "com.skcraft.launcher.FancyLauncher",
            "icon.png", "instance_icon.png", "custom_instance_icon.png", "tray_ok.png", "tray_closed.png",
            "launcher_bg.jpg", "bootstrapper_icon.png"),
    /** The plain launcher (launcher). */
    CLASSIC("classic", "Classic", "launcher-classic.bin", "com.skcraft.launcher.Launcher",
            "icon.png", "instance_icon.png", "custom_instance_icon.png", "tray_ok.png", "tray_closed.png",
            "bootstrapper_icon.png");

    /** Style used for new profiles and for profiles saved before styles existed. */
    public static final LauncherStyle DEFAULT = FANCY;

    private final String id;
    private final String label;
    private final String templateResource;
    private final String launcherClass;
    private final List<String> imageSlots;

    LauncherStyle(String id, String label, String templateResource, String launcherClass, String... imageSlots) {
        this.id = id;
        this.label = label;
        this.templateResource = templateResource;
        this.launcherClass = launcherClass;
        this.imageSlots = Collections.unmodifiableList(Arrays.asList(imageSlots));
    }

    /** Stable id, as saved in the profile. */
    @JsonValue
    public String getId() {
        return id;
    }

    /** Name shown in the settings dropdown. */
    public String getLabel() {
        return label;
    }

    /** File name of the bundled template jar, inside the creator templates resource folder. */
    public String getTemplateResource() {
        return templateResource;
    }

    /** Class the bootstrap should start for this style. */
    public String getLauncherClass() {
        return launcherClass;
    }

    /** Image resource names this style's launcher uses, in form order. */
    public List<String> getImageSlots() {
        return imageSlots;
    }

    /** True if this style's launcher uses the given image resource. */
    public boolean supportsImage(String resourceName) {
        return imageSlots.contains(resourceName);
    }

    /** Every image slot of every style, in form order, without duplicates. */
    public static List<String> allImageSlots() {
        Set<String> all = new LinkedHashSet<>();
        for (LauncherStyle style : values()) {
            all.addAll(style.imageSlots);
        }
        return Collections.unmodifiableList(new ArrayList<>(all));
    }

    /** Finds a style by id; a missing or unknown id gives {@link #DEFAULT}. */
    @JsonCreator
    public static LauncherStyle fromId(String id) {
        for (LauncherStyle style : values()) {
            if (style.id.equalsIgnoreCase(id == null ? "" : id.trim())) {
                return style;
            }
        }
        return DEFAULT;
    }

    @Override
    public String toString() {
        return label;
    }
}
