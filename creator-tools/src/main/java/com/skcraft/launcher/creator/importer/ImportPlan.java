package com.skcraft.launcher.creator.importer;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * Everything learned from a pack manifest, before any I/O is done on it.
 */
@Data
public class ImportPlan {

    private PackFormat format;
    private String name;
    private String version;
    private String minecraftVersion;
    /** Null for a vanilla pack. */
    private LoaderSpec loader;
    /** Total number of files listed in the manifest. */
    private int manifestFileCount;
    /** Archive folders whose contents are copied into src, in order (later ones win). */
    private List<String> overrideDirs = new ArrayList<>();
    /** CurseForge files that still need API resolution. */
    private List<CurseRef> curseRefs = new ArrayList<>();
    /** Files with a known URL. */
    private List<PlannedFile> downloads = new ArrayList<>();
    /** Files the user must fetch by hand. */
    private List<PlannedFile> manual = new ArrayList<>();
    /** Files for servers only (Modrinth env.client unsupported); not part of the client pack. */
    private List<PlannedFile> serverOnly = new ArrayList<>();
    /** Human-readable descriptions of files left out on purpose. */
    private List<String> skipped = new ArrayList<>();

    /**
     * Gets the pack title shown in the launcher.
     *
     * @return name plus version
     */
    public String getTitle() {
        return version == null || version.isEmpty() ? name : name + " " + version;
    }

    /**
     * Gets a filesystem-safe lowercase name for the pack, used for the folder and manifest name.
     *
     * @return the slug
     */
    public String getSlug() {
        String slug = name.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9_\\-.]+", "-");
        slug = slug.replaceAll("^[-.]+|[-.]+$", "");
        return slug.isEmpty() ? "imported-pack" : slug;
    }
}
