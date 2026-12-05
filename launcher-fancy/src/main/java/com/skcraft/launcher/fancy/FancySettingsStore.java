package com.skcraft.launcher.fancy;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.File;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Loads and atomically saves {@link FancySettings} in {@code <baseDir>/fancy-settings.json}.
 * Missing or corrupt files always fall back to defaults instead of failing startup.
 */
public final class FancySettingsStore {

    /** File name inside the launcher base directory. */
    public static final String FILE_NAME = "fancy-settings.json";

    private static final Logger log = Logger.getLogger(FancySettingsStore.class.getName());
    private static final ObjectMapper MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
            .enable(SerializationFeature.INDENT_OUTPUT);

    private FancySettingsStore() {
    }

    /** Returns the settings file for the given launcher base directory. */
    public static File fileIn(File baseDir) {
        return new File(baseDir, FILE_NAME);
    }

    /** Loads settings from disk, returning defaults if the file is missing, unreadable, or corrupt. */
    public static FancySettings load(File file) {
        if (file == null || !file.isFile()) {
            return new FancySettings();
        }
        try {
            FancySettings loaded = MAPPER.readValue(file, FancySettings.class);
            return loaded != null ? loaded : new FancySettings();
        } catch (Exception e) {
            log.log(Level.WARNING, "Ignoring unreadable Fancy settings at " + file + ": " + e.getMessage());
            return new FancySettings();
        }
    }

    /** Writes settings to a temp file in the same directory and atomically moves it into place. */
    public static void save(File file, FancySettings settings) throws IOException {
        Path target = file.toPath().toAbsolutePath();
        Path parent = target.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path temp = Files.createTempFile(parent, "fancy-settings-", ".tmp");
        try {
            MAPPER.writeValue(temp.toFile(), settings);
            moveIntoPlace(temp, target);
        } catch (IOException | RuntimeException e) {
            Files.deleteIfExists(temp);
            throw e;
        }
    }

    /** Saves settings, logging any I/O failure without throwing to UI callers. */
    public static void saveQuietly(File file, FancySettings settings) {
        try {
            save(file, settings);
        } catch (IOException e) {
            log.log(Level.WARNING, "Failed to save Fancy settings to " + file, e);
        }
    }

    private static void moveIntoPlace(Path temp, Path target) throws IOException {
        try {
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
