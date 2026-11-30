package com.skcraft.launcher.creator.branding;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

/** Per-PC settings, stored in {@code ~/.skcraft/creator-settings.json}. */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class BrandingSettings {

    /** Public site root, e.g. "https://example.com". */
    private String siteUrl = "";
    /** Directory on this PC that the site serves, e.g. "/media/Web". */
    private String webRoot = "/media/Web";
    /** Where branded launcher jars are written. Blank means {@code <webRoot>/MC/launchers}. */
    private String launchersDir = "";
    /** Folder the last image override was picked from; the image file chooser opens there. Blank = home folder. */
    private String lastImageDir = "";

    /** Returns the effective launchers directory path. */
    public String effectiveLaunchersDir() {
        if (launchersDir != null && !launchersDir.trim().isEmpty()) {
            return launchersDir.trim();
        }
        return webRoot.replaceAll("[/\\\\]+$", "") + "/MC/launchers";
    }
}
