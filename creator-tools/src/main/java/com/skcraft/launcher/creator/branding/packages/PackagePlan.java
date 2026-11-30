package com.skcraft.launcher.creator.branding.packages;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Pure: the fixed (non-runtime) entries of a package, in archive order. */
public final class PackagePlan {

    private PackagePlan() {
    }

    /**
     * List the folder, marker, bootstrap, README and start file (script or exe). The runtime tree is added
     * separately by {@link RuntimeTree}.
     *
     * @param platform target system
     * @param displayName human name for the README
     * @param folder folder name inside the archive (see {@link PackageLayout#folderName})
     * @param bootstrapJar the edition's bootstrap jar on disk
     * @param stubExe the generic Windows stub's bytes (ignored for Linux, may be null there)
     * @return the entries
     */
    public static List<PackageEntry> fixedEntries(PackagePlatform platform, String displayName, String folder,
            File bootstrapJar, byte[] stubExe) {
        String root = folder + "/";
        List<PackageEntry> entries = new ArrayList<>();
        entries.add(PackageEntry.directory(root));
        entries.add(PackageEntry.text(root + PackageLayout.PORTABLE_MARKER, "", false));
        entries.add(PackageEntry.file(root + PackageLayout.BOOTSTRAP_JAR, bootstrapJar, false));
        entries.add(PackageEntry.text(root + "README.txt", PackageLayout.readme(platform, displayName, folder),
                false));
        if (platform == PackagePlatform.WINDOWS) {
            entries.add(PackageEntry.bytes(root + PackageLayout.exeName(folder), stubExe, true));
        } else {
            entries.add(PackageEntry.text(root + PackageLayout.START_SCRIPT, PackageLayout.startScript(), true));
        }
        return entries;
    }
}
