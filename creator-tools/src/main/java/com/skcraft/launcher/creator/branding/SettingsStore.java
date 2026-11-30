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

    /** Saves the settings atomically, creating the folder if needed. */
    public void save(BrandingSettings settings) throws IOException {
        SafeWrite.replace(file, temp -> MAPPER.writeValue(temp, settings));
    }

    /** The remembered image folder, or "" if none is saved yet. */
    public String lastImageDir() {
        try {
            return file.isFile() ? load("").getLastImageDir() : "";
        } catch (IOException e) {
            return "";
        }
    }

    /**
     * Remembers the folder an image was picked from. Does nothing until the settings file exists, so the first save
     * of Launcher Settings can still offer its guess for the site address.
     */
    public void rememberImageDir(String dir) throws IOException {
        if (file.isFile()) {
            BrandingSettings settings = load("");
            settings.setLastImageDir(dir);
            save(settings);
        }
    }
}
