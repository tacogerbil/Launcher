package com.skcraft.launcher.creator.branding;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Per-modpack launcher branding, stored in {@code <workspace>/.modpacks/launcher/launcher-profile.json}.
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class BrandingProfile {

    /** Human-readable name shown in window titles, e.g. "Aj's Cobbleverse". */
    private String displayName = "";
    /** Short name used for data folders and the game's version type, e.g. "Cobbleverse". */
    private String shortName = "";
    /** Player name used for offline play. */
    private String offlinePlayerName = "Player";
    /** Output jar name without the ".jar" extension. */
    private String jarName = "";
    /** Fixed launcher version. Blank means "generate a date-based version at build time". */
    private String version = "";
    /** Editions to build. Profiles saved before editions existed load as just the default style. */
    private List<LauncherStyle> styles = new ArrayList<>(Collections.singletonList(LauncherStyle.DEFAULT));
    /** The edition that keeps the original file names (and so keeps self-updating installed bootstraps). */
    private LauncherStyle mainStyle = LauncherStyle.DEFAULT;
    /** Also build a Windows zip that carries its own Java (one download for players, nothing to install). */
    private boolean javaPackageWindows = true;
    /** Also build a Linux / SteamOS tar.gz that carries its own Java. */
    private boolean javaPackageLinux = true;
    /** Public URL of the workspace's _upload folder. Blank means "derive it from the site URL". */
    private String uploadUrl = "";

    /** Sets the editions; duplicates are dropped, and null or empty means just the default style. */
    public void setStyles(List<LauncherStyle> styles) {
        Set<LauncherStyle> unique = new LinkedHashSet<>();
        if (styles != null) {
            for (LauncherStyle style : styles) {
                if (style != null) {
                    unique.add(style);
                }
            }
        }
        if (unique.isEmpty()) {
            unique.add(LauncherStyle.DEFAULT);
        }
        this.styles = new ArrayList<>(unique);
    }

    /** Sets the main edition; null means the default style. */
    public void setMainStyle(LauncherStyle mainStyle) {
        this.mainStyle = mainStyle == null ? LauncherStyle.DEFAULT : mainStyle;
    }

    /** Builds a starting profile for a workspace folder name. */
    public static BrandingProfile defaultsFor(String workspaceName) {
        BrandingProfile profile = new BrandingProfile();
        profile.setDisplayName(workspaceName);
        profile.setShortName(workspaceName);
        profile.setJarName(workspaceName.trim().replaceAll("[^A-Za-z0-9._-]+", "_"));
        return profile;
    }
}
