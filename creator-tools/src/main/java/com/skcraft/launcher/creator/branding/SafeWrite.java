package com.skcraft.launcher.creator.branding;

import java.io.File;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Replaces a file without leaving it half-written: the new content goes to a {@code .tmp} sibling first, which is
 * then moved over the target. If writing fails, the old file is left untouched.
 */
public final class SafeWrite {

    private SafeWrite() {
    }

    /** Writes the complete new content of a file into a temporary file. */
    public interface Body {
        /**
         * Writes the new content.
         *
         * @param temp the temporary file to fill
         * @throws IOException if the content cannot be written
         */
        void writeTo(File temp) throws IOException;
    }

    /**
     * Writes {@code target} through a temporary file and moves it into place, creating the parent folder if needed.
     *
     * @param target the file to replace
     * @param body   writes the new content into the temporary file
     * @throws IOException if the folder cannot be created, the content cannot be written or the move fails
     */
    public static void replace(File target, Body body) throws IOException {
        File dir = target.getAbsoluteFile().getParentFile();
        if (!dir.isDirectory() && !dir.mkdirs()) {
            throw new IOException("Cannot create " + dir);
        }
        File temp = new File(dir, target.getName() + ".tmp");
        try {
            body.writeTo(temp);
            move(temp.toPath(), target.toPath());
        } finally {
            temp.delete();
        }
    }

    private static void move(Path from, Path to) throws IOException {
        try {
            Files.move(from, to, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(from, to, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
