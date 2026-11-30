package com.skcraft.launcher.creator.importer;

import lombok.Data;

/**
 * One file of a pack that is fetched from a remote location at build time.
 */
@Data
public class PlannedFile {

    /** Target path relative to the pack's src folder, using '/' separators. */
    private String path;
    private String url;
    /** SHA-1 hex, or null if unknown. */
    private String sha1;
    private String name;
    /** Project page, for files that need a manual download. */
    private String pageUrl;
    /** Why the file is not downloaded automatically, if it isn't. */
    private String note;
    /** Where the file comes from (CurseForge, Modrinth or manual). */
    private String source;
    private boolean required = true;
    /** True if the Modrinth index says this file must not go on a server (env.server unsupported). */
    private boolean serverUnsupported;
}
