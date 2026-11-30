package com.skcraft.launcher.creator.importer;

import java.io.File;

/** Picks the Java executable used to run server installers. */
public final class JavaLocator {

    private JavaLocator() {
    }

    /**
     * @param javaHome value of JAVA_HOME, may be null or empty
     * @return {@code <javaHome>/bin/java} if that file exists, else plain {@code java} (found on PATH)
     */
    public static String find(String javaHome) {
        if (javaHome != null && !javaHome.trim().isEmpty()) {
            File java = new File(new File(javaHome.trim(), "bin"), "java");
            if (java.isFile()) {
                return java.getAbsolutePath();
            }
        }
        return "java";
    }

    /** @return the executable for the current environment */
    public static String find() {
        return find(System.getenv("JAVA_HOME"));
    }
}
