package com.skcraft.launcher.creator.branding.packages;

import lombok.Value;

import java.io.File;

/** One thing to put in a package archive. Paths use {@code /} and start with the package folder. */
@Value
public class PackageEntry {

    /** What kind of archive entry this is. */
    public enum Kind { DIRECTORY, FILE, SYMLINK }

    /** Unix permissions for directories and plain or executable files. */
    public static int modeFor(Kind kind, boolean executable) {
        return kind == Kind.DIRECTORY || executable ? 0755 : 0644;
    }

    Kind kind;
    String path;
    /** Content of a FILE entry read from disk; null if {@link #content} is set. */
    File source;
    /** Content of a FILE entry held in memory; null if {@link #source} is set. */
    byte[] content;
    /** Link target of a SYMLINK entry. */
    String linkTarget;
    int mode;

    public static PackageEntry directory(String path) {
        return new PackageEntry(Kind.DIRECTORY, path, null, null, null, modeFor(Kind.DIRECTORY, true));
    }

    public static PackageEntry file(String path, File source, boolean executable) {
        return new PackageEntry(Kind.FILE, path, source, null, null, modeFor(Kind.FILE, executable));
    }

    public static PackageEntry text(String path, String text, boolean executable) {
        return new PackageEntry(Kind.FILE, path, null, text.getBytes(java.nio.charset.StandardCharsets.UTF_8), null,
                modeFor(Kind.FILE, executable));
    }

    public static PackageEntry bytes(String path, byte[] data, boolean executable) {
        return new PackageEntry(Kind.FILE, path, null, data, null, modeFor(Kind.FILE, executable));
    }

    public static PackageEntry symlink(String path, String target) {
        return new PackageEntry(Kind.SYMLINK, path, null, null, target, 0777);
    }
}
