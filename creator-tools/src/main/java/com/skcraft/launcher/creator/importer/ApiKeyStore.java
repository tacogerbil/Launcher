package com.skcraft.launcher.creator.importer;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.attribute.PosixFilePermission;
import java.util.EnumSet;
import java.util.Map;

/**
 * Finds the CurseForge API key: env var CURSEFORGE_API_KEY first, then a one-line file. The key is never logged.
 */
public class ApiKeyStore {

    public static final String ENV_NAME = "CURSEFORGE_API_KEY";

    private final Map<String, String> env;
    private final File file;

    public ApiKeyStore(Map<String, String> env, File file) {
        this.env = env;
        this.file = file;
    }

    /**
     * Creates the store used by the application (system env, ~/.skcraft/curseforge-api-key).
     *
     * @return the store
     */
    public static ApiKeyStore standard() {
        return new ApiKeyStore(System.getenv(), new File(new File(System.getProperty("user.home"), ".skcraft"), "curseforge-api-key"));
    }

    /**
     * Looks for a saved key.
     *
     * @return the key, or null if none is configured
     * @throws IOException if the key file exists but cannot be read
     */
    public String find() throws IOException {
        String fromEnv = env.get(ENV_NAME);
        if (fromEnv != null && !fromEnv.trim().isEmpty()) {
            return fromEnv.trim();
        }
        if (file.isFile()) {
            for (String line : Files.readAllLines(file.toPath(), StandardCharsets.UTF_8)) {
                if (!line.trim().isEmpty()) {
                    return line.trim();
                }
            }
        }
        return null;
    }

    /**
     * Saves a key to the key file, readable only by the current user where supported.
     *
     * @param key the key
     * @throws IOException on write failure
     */
    public void save(String key) throws IOException {
        file.getParentFile().mkdirs();
        Files.write(file.toPath(), (key.trim() + "\n").getBytes(StandardCharsets.UTF_8));
        try {
            Files.setPosixFilePermissions(file.toPath(),
                    EnumSet.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE));
        } catch (UnsupportedOperationException ignored) {
            // non-POSIX filesystem (Windows)
        }
    }

    /**
     * Gets the location of the key file, for messages.
     *
     * @return the file
     */
    public File getFile() {
        return file;
    }
}
