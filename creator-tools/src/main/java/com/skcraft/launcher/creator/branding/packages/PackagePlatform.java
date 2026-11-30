package com.skcraft.launcher.creator.branding.packages;

import com.skcraft.launcher.util.Environment;
import com.skcraft.launcher.util.Platform;

/**
 * A system a Java-included package is built for. Pure data: which Mojang runtime to fetch, how the archive is
 * named and which file proves the runtime is complete.
 */
public enum PackagePlatform {

    WINDOWS("Windows", "windows", ".zip", Platform.WINDOWS, "windows-x64", "bin/javaw.exe"),
    LINUX("Linux / SteamOS", "linux", ".tar.gz", Platform.LINUX, "linux", "bin/java");

    private final String label;
    private final String suffix;
    private final String extension;
    private final Platform platform;
    private final String runtimeKey;
    private final String javaBinary;

    PackagePlatform(String label, String suffix, String extension, Platform platform, String runtimeKey,
            String javaBinary) {
        this.label = label;
        this.suffix = suffix;
        this.extension = extension;
        this.platform = platform;
        this.runtimeKey = runtimeKey;
        this.javaBinary = javaBinary;
    }

    /** Name shown to the owner. */
    public String getLabel() {
        return label;
    }

    /** Mojang's key for this system in the Java runtime index, e.g. {@code windows-x64}. */
    public String getRuntimeKey() {
        return runtimeKey;
    }

    /** Path inside the runtime root of the program that must exist, relative to {@code java/}. */
    public String getJavaBinary() {
        return javaBinary;
    }

    /** The environment used to pick the runtime build (64-bit x86 of the target system). */
    public Environment targetEnvironment() {
        return new Environment(platform, "", "amd64");
    }

    /** Archive file name for an edition, e.g. {@code Pack-windows.zip} or {@code Pack-classic-linux.tar.gz}. */
    public String archiveName(String editionBaseName) {
        return editionBaseName + "-" + suffix + extension;
    }

    /** True for the archive type that keeps unix permissions. */
    public boolean isTar() {
        return this == LINUX;
    }
}
