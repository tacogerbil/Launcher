package com.skcraft.launcher.creator.branding.packages;

/**
 * Pure text and names for a package folder: folder/exe name, start script and README.
 * The layout is {@code <Folder>/portable.txt, bootstrap.jar, java/, <Folder>.exe (Windows), start.sh (Linux),
 * README.txt}.
 */
public final class PackageLayout {

    /** Fixed name of the bootstrap jar inside the package (the Windows stub looks for exactly this). */
    public static final String BOOTSTRAP_JAR = "bootstrap.jar";
    /** Marker file that makes the bootstrap keep everything in its own folder. */
    public static final String PORTABLE_MARKER = "portable.txt";
    /** Folder holding the bundled Java. */
    public static final String JAVA_DIR = "java";
    /** Linux start script name. */
    public static final String START_SCRIPT = "start.sh";

    private PackageLayout() {
    }

    /** Turns a display name into a safe folder / exe name; falls back to "Launcher" if nothing is left. */
    public static String folderName(String displayName) {
        String clean = displayName == null ? "" : displayName.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]+", " ")
                .replaceAll("\\s+", " ").trim().replaceAll("^\\.+|\\.+$", "");
        return clean.isEmpty() ? "Launcher" : clean;
    }

    /** Name of the Windows exe inside the folder. */
    public static String exeName(String folder) {
        return folder + ".exe";
    }

    /** The Linux start script. Works from any current directory and when started through a symlink. */
    public static String startScript() {
        return "#!/bin/sh\n"
                + "cd \"$(dirname \"$(readlink -f \"$0\")\")\" && exec ./java/bin/java -jar bootstrap.jar \"$@\"\n";
    }

    /** Plain-words instructions for the person who gets the package. */
    public static String readme(PackagePlatform platform, String displayName, String folder) {
        StringBuilder t = new StringBuilder();
        t.append(displayName).append("\n").append(displayName.replaceAll(".", "=")).append("\n\n");
        t.append("1. Unzip/extract this whole folder somewhere you can write to, for example your Desktop\n");
        t.append("   or home folder. Do not put it in Program Files or another protected place.\n");
        if (platform == PackagePlatform.WINDOWS) {
            t.append("2. Double-click \"").append(exeName(folder)).append("\".\n");
        } else {
            t.append("2. Run \"").append(START_SCRIPT).append("\" (double-click it and choose Run, or type ./")
                    .append(START_SCRIPT).append(" in a terminal).\n");
            t.append("   SteamOS: switch to Desktop Mode, open Steam, choose Games > Add a Non-Steam Game,\n");
            t.append("   browse to \"").append(START_SCRIPT).append("\" and add it.\n");
        }
        t.append("\nJava is included in the \"java\" folder. Nothing is installed on your computer and no settings\n");
        t.append("or other launchers are touched.\n\n");
        t.append("To uninstall, delete this folder.\n");
        return t.toString();
    }
}
