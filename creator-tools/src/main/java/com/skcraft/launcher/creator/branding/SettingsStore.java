package com.skcraft.launcher.creator.branding;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.File;
import java.io.IOException;

/** Reads and writes {@link BrandingSettings} as JSON. */
public class SettingsStore {

    private static final ObjectMapper MAPPER = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

    private final File file;

    public SettingsStore(File file) {
        this.file = file;
    }

    /** The per-user location, {@code ~/.skcraft/creator-settings.json}. */
    public static SettingsStore standard() {
        return new SettingsStore(new File(new File(System.getProperty("user.home"), ".skcraft"),
                "creator-settings.json"));
    }

    /** Loads the settings, or returns defaults (with the given site URL) if nothing was saved yet. */
    public BrandingSettings load(String defaultSiteUrl) throws IOException {
        if (!file.isFile()) {
            BrandingSettings defaults = new BrandingSettings();
            defaults.setSiteUrl(defaultSiteUrl);
            return defaults;
        }
        return MAPPER.readValue(file, BrandingSettings.class);
    }

    /** Saves the settings, creating the folder if needed. */
    public void save(BrandingSettings settings) throws IOException {
        File dir = file.getParentFile();
        if (!dir.isDirectory() && !dir.mkdirs()) {
            throw new IOException("Cannot create " + dir);
        }
        MAPPER.writeValue(file, settings);
    }
}
