package com.skcraft.launcher.launch.runtime.download;

import com.google.common.hash.Hashing;
import com.google.common.io.Files;
import lombok.extern.java.Log;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Map;

import static com.skcraft.launcher.LauncherUtils.checkInterrupted;

/**
 * Builds a runtime directory tree from downloaded blobs: verifies SHA-1, sets executable bits,
 * creates links, and makes sure a {@code release} file exists.
 */
@Log
public final class RuntimeStager {

    private RuntimeStager() {
    }

    /**
     * Materialise the manifest into {@code staged}.
     *
     * @param manifest the parsed manifest
     * @param blobs downloaded files keyed by SHA-1
     * @param staged empty target directory
     * @throws IOException on a hash mismatch or disk error
     * @throws InterruptedException if cancelled
     */
    static void stage(RuntimeManifest manifest, Map<String, File> blobs, File staged)
            throws IOException, InterruptedException {
        for (Map.Entry<String, RuntimeManifest.FileEntry> e : manifest.files.entrySet()) {
            checkInterrupted();
            File dest = new File(staged, e.getKey());
            RuntimeManifest.FileEntry entry = e.getValue();
            if ("directory".equals(entry.type)) {
                dest.mkdirs();
            } else if ("file".equals(entry.type)) {
                copyVerified(blobs.get(entry.raw().sha1), dest, entry);
            }
        }
        // Links last so nothing is ever written through one.
        for (Map.Entry<String, RuntimeManifest.FileEntry> e : manifest.files.entrySet()) {
            if ("link".equals(e.getValue().type)) {
                link(new File(staged, e.getKey()), e.getValue().target);
            }
        }
    }

    private static void copyVerified(File source, File dest, RuntimeManifest.FileEntry entry) throws IOException {
        String actual = Files.hash(source, Hashing.sha1()).toString();
        if (!actual.equalsIgnoreCase(entry.raw().sha1)) {
            throw new IOException("SHA-1 mismatch for " + dest.getName() + " (expected " + entry.raw().sha1 + ")");
        }
        dest.getParentFile().mkdirs();
        java.nio.file.Files.copy(source.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING);
        if (entry.executable) {
            dest.setExecutable(true, false);
        }
    }

    private static void link(File linkFile, String target) throws IOException {
        linkFile.getParentFile().mkdirs();
        try {
            java.nio.file.Files.createSymbolicLink(linkFile.toPath(), Paths.get(target));
        } catch (IOException | UnsupportedOperationException | SecurityException e) {
            // e.g. Windows without symlink rights: fall back to a copy when the target is a file.
            File resolved = new File(linkFile.getParentFile(), target);
            if (resolved.isFile()) {
                java.nio.file.Files.copy(resolved.toPath(), linkFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
            } else {
                log.warning("Could not create link " + linkFile + " -> " + target + ": " + e);
            }
        }
    }

    /**
     * Find the directory holding {@code bin/} (macOS nests it under {@code jre.bundle/Contents/Home}).
     *
     * @param installDir the install directory
     * @return the runtime root
     */
    public static File runtimeRoot(File installDir) {
        File mac = new File(installDir, "jre.bundle/Contents/Home");
        return mac.isDirectory() ? mac : installDir;
    }

    /**
     * Write a minimal {@code release} file if the manifest had none (the finder needs one).
     *
     * @param installDir the staged directory
     * @param versionName version label from the index, may be null
     * @throws IOException on disk error
     */
    static void writeReleaseIfMissing(File installDir, String versionName) throws IOException {
        File release = new File(runtimeRoot(installDir), "release");
        if (!release.exists() && versionName != null) {
            Files.write("JAVA_VERSION=\"" + versionName + "\"\n", release, StandardCharsets.UTF_8);
        }
    }
}
