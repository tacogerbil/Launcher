package com.skcraft.launcher.creator.importer;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermissions;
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
     * Saves a key to the key file. On POSIX filesystems the file is created owner-only (rw-------) in the first
     * place, through a temp file that is then moved over the target, so the key is never readable by others.
     *
     * @param key the key
     * @throws IOException on write failure
     */
    public void save(String key) throws IOException {
        byte[] data = (key.trim() + "\n").getBytes(StandardCharsets.UTF_8);
        Path target = file.toPath().toAbsolutePath();
        Path dir = target.getParent();
        boolean posix = dir.getFileSystem().supportedFileAttributeViews().contains("posix");
        if (!posix) {
            Files.createDirectories(dir);
            Files.write(target, data);
            return;
        }
        Files.createDirectories(dir, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rwx------")));
        Path temp = Files.createTempFile(dir, ".key-", ".tmp",
                PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
        try {
            Files.write(temp, data);
            try {
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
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
