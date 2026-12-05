package com.skcraft.launcher.fancy.steam;

import com.skcraft.launcher.fancy.steam.BinaryVdf.VdfMap;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Thin filesystem adapter for Steam shortcut files, rolling backups, and grid artwork.
 * Contains no Steam business rules.
 */
public final class SteamFiles {

    private static final String BACKUP_PREFIX = "shortcuts.vdf.bak-";
    private static final int MAX_BACKUPS = 3;
    private static final DateTimeFormatter BACKUP_STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private SteamFiles() {
    }

    /** Reads {@code shortcuts.vdf}, or returns an empty root map if the file does not exist. */
    public static VdfMap readShortcuts(Path shortcutsFile) throws IOException {
        if (!Files.isRegularFile(shortcutsFile)) {
            return new VdfMap();
        }
        return BinaryVdf.read(Files.readAllBytes(shortcutsFile));
    }

    /** Reads a UTF-8 text file if present, or returns {@code null} if missing. */
    public static String readTextIfPresent(Path file) throws IOException {
        if (!Files.isRegularFile(file)) {
            return null;
        }
        return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
    }

    /**
     * Backs up any existing {@code shortcuts.vdf} to {@code shortcuts.vdf.bak-<yyyyMMdd-HHmmss>}
     * (keeping the newest 3 backups), then writes {@code root} via temp file + atomic move.
     */
    public static void writeShortcutsWithBackup(Path shortcutsFile, VdfMap root, LocalDateTime now)
            throws IOException {
        Path target = shortcutsFile.toAbsolutePath();
        Path parent = target.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        if (Files.isRegularFile(target)) {
            backupExisting(target, parent, now);
            pruneOldBackups(parent);
        }
        writeBytesAtomically(target, BinaryVdf.write(root));
    }

    /**
     * Writes the launcher's Steam artwork into {@code gridDir} and copies the icon to {@code portableIconFile}.
     */
    public static void writeArt(Path gridDir, Path portableIconFile, String unsignedAppId,
            BufferedImage icon, BufferedImage background) throws IOException {
        Files.createDirectories(gridDir);
        if (icon != null) {
            if (portableIconFile.getParent() != null) {
                Files.createDirectories(portableIconFile.getParent());
            }
            writePngAtomically(portableIconFile, icon);
            writePngAtomically(gridDir.resolve(unsignedAppId + "_icon.png"), icon);
            writePngAtomically(gridDir.resolve(unsignedAppId + "_logo.png"), icon);
        }
        if (background != null) {
            writePngAtomically(gridDir.resolve(unsignedAppId + "_hero.png"),
                    SteamArtGeometry.renderCover(background, SteamArtGeometry.HERO_WIDTH, SteamArtGeometry.HERO_HEIGHT));
            writePngAtomically(gridDir.resolve(unsignedAppId + ".png"),
                    SteamArtGeometry.renderCover(background, SteamArtGeometry.WIDE_WIDTH, SteamArtGeometry.WIDE_HEIGHT));
            writePngAtomically(gridDir.resolve(unsignedAppId + "p.png"),
                    SteamArtGeometry.renderPortrait(background, icon));
        }
    }

    /** Removes our 5 grid art files (if {@code unsignedAppId} is known) and the portable Steam icon copy. */
    public static void removeArt(Path gridDir, Path portableIconFile, String unsignedAppId) throws IOException {
        if (unsignedAppId != null && !unsignedAppId.isEmpty() && gridDir != null) {
            for (String name : SteamArtGeometry.gridFileNames(unsignedAppId)) {
                Files.deleteIfExists(gridDir.resolve(name));
            }
        }
        if (portableIconFile != null) {
            Files.deleteIfExists(portableIconFile);
        }
    }

    /** Lists direct child directories of {@code parent}, or an empty list if absent. */
    public static List<Path> listSubdirectories(Path parent) throws IOException {
        List<Path> dirs = new ArrayList<>();
        if (!Files.isDirectory(parent)) {
            return dirs;
        }
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(parent)) {
            for (Path entry : stream) {
                if (Files.isDirectory(entry)) {
                    dirs.add(entry);
                }
            }
        }
        return dirs;
    }

    /** Lists direct child files of {@code parent}, or an empty list if absent. */
    public static List<Path> listFilesQuietly(Path parent) {
        List<Path> files = new ArrayList<>();
        if (!Files.isDirectory(parent)) {
            return files;
        }
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(parent)) {
            for (Path entry : stream) {
                files.add(entry);
            }
        } catch (IOException ignored) {
            // Return whatever we gathered.
        }
        return files;
    }

    private static void backupExisting(Path target, Path parent, LocalDateTime now) throws IOException {
        String baseName = BACKUP_PREFIX + BACKUP_STAMP.format(now);
        Path backup = parent.resolve(baseName);
        int suffix = 1;
        while (Files.exists(backup)) {
            backup = parent.resolve(baseName + "-" + suffix++);
        }
        Files.copy(target, backup);
    }

    private static void pruneOldBackups(Path parent) throws IOException {
        List<Path> backups = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(parent, BACKUP_PREFIX + "*")) {
            for (Path entry : stream) {
                if (Files.isRegularFile(entry)) {
                    backups.add(entry);
                }
            }
        }
        if (backups.size() <= MAX_BACKUPS) {
            return;
        }
        Collections.sort(backups, Comparator.comparing(p -> p.getFileName().toString()));
        for (int i = 0; i < backups.size() - MAX_BACKUPS; i++) {
            Files.deleteIfExists(backups.get(i));
        }
    }

    private static void writeBytesAtomically(Path target, byte[] bytes) throws IOException {
        Path temp = Files.createTempFile(target.getParent(), "shortcuts-", ".tmp");
        try {
            Files.write(temp, bytes);
            moveIntoPlace(temp, target);
        } catch (IOException | RuntimeException e) {
            Files.deleteIfExists(temp);
            throw e;
        }
    }

    private static void writePngAtomically(Path target, BufferedImage image) throws IOException {
        Path temp = Files.createTempFile(target.getParent(), "steam-art-", ".tmp");
        try {
            if (!ImageIO.write(image, "png", temp.toFile())) {
                throw new IOException("No PNG ImageIO writer available");
            }
            moveIntoPlace(temp, target);
        } catch (IOException | RuntimeException e) {
            Files.deleteIfExists(temp);
            throw e;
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
