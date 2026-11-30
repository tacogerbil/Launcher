package com.skcraft.launcher.creator.branding.packages;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Moves a finished temp file into place, first backing up any existing file to {@code old/} next to it. */
final class FileReplacer {

    private static final DateTimeFormatter BACKUP_STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private FileReplacer() {
    }

    static void replace(File temp, File target, LocalDateTime now, List<String> log) throws IOException {
        if (target.exists()) {
            String name = target.getName();
            int dot = name.endsWith(".tar.gz") ? name.length() - 7 : name.lastIndexOf('.');
            String stem = dot < 0 ? name : name.substring(0, dot);
            File old = new File(new File(target.getParentFile(), "old"),
                    stem + "-" + BACKUP_STAMP.format(now) + name.substring(stem.length()));
            old.getParentFile().mkdirs();
            Files.move(target.toPath(), old.toPath(), StandardCopyOption.REPLACE_EXISTING);
            log.add("Backed up old " + name + " to " + old);
        }
        Files.move(temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }
}
