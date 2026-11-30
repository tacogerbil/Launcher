package com.skcraft.launcher.launch.runtime;

/**
 * Pure helpers for deciding whether the JVM that is running the launcher can also run the game
 * (used by launcher packages that ship their own Java: the running JVM is then the right one).
 */
public final class CurrentJvm {

    private CurrentJvm() {
    }

    /**
     * Get the major version from a {@code java.version} style string: {@code 1.8.0_292} is 8,
     * {@code 17.0.15} is 17, {@code 21} is 21, {@code 25-ea} is 25.
     *
     * @param javaVersion the version string, may be null
     * @return the major version, or 0 if it cannot be read
     */
    public static int majorOf(String javaVersion) {
        if (javaVersion == null) {
            return 0;
        }
        String[] parts = javaVersion.trim().split("[._\\-+]");
        try {
            int first = Integer.parseInt(parts[0]);
            if (first == 1 && parts.length > 1) {
                return Integer.parseInt(parts[1]);
            }
            return first;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /**
     * Check whether a {@code java.version} string has the wanted major version.
     *
     * @param javaVersion the version string, may be null
     * @param wantedMajor the major version the game needs
     * @return true if they match
     */
    public static boolean hasMajor(String javaVersion, int wantedMajor) {
        int major = majorOf(javaVersion);
        return major > 0 && major == wantedMajor;
    }
}
