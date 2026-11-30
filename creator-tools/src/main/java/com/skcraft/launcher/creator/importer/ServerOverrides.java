package com.skcraft.launcher.creator.importer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Which pack override files belong on a server. Pure: no I/O. */
public final class ServerOverrides {

    private static final Set<String> CLIENT_FOLDERS = new HashSet<>(Arrays.asList("resourcepacks", "shaderpacks"));
    private static final Set<String> CLIENT_FILES = new HashSet<>(Arrays.asList("options.txt", "optionsof.txt", "servers.dat"));

    private ServerOverrides() {
    }

    /**
     * @param plan the plan
     * @return archive folders to copy, later ones win: Modrinth uses overrides then server-overrides (never
     *         client-overrides); CurseForge uses the manifest's folder
     */
    public static List<String> dirsFor(ImportPlan plan) {
        if (plan.getFormat() == PackFormat.MODRINTH) {
            return Arrays.asList("overrides", "server-overrides");
        }
        return new ArrayList<>(plan.getOverrideDirs());
    }

    /**
     * Maps a zip entry name to its path inside the server folder.
     *
     * @param entryName the zip entry name
     * @param dir the override folder name, e.g. "overrides"
     * @return the relative destination path, or null if the entry is outside {@code dir} or is client-only content
     */
    public static String map(String entryName, String dir) {
        String name = entryName.replace('\\', '/');
        String prefix = dir + "/";
        if (!name.startsWith(prefix) || name.length() == prefix.length()) {
            return null;
        }
        String rel = name.substring(prefix.length());
        int slash = rel.indexOf('/');
        boolean clientFolder = slash > 0 && CLIENT_FOLDERS.contains(rel.substring(0, slash));
        boolean clientFile = slash < 0 && CLIENT_FILES.contains(rel);
        return clientFolder || clientFile ? null : rel;
    }
}
