package com.skcraft.launcher.creator.importer;

import lombok.Value;

/** An official server pack file on CurseForge. */
@Value
public class ServerPackInfo {
    long modId;
    long fileId;
    String fileName;
    long length;
    /** SHA-1 hex (lowercase), or null if CurseForge gave none. */
    String sha1;
    /** Direct download URL, or null if the author blocks third-party downloads. */
    String downloadUrl;
    /** Browser page of the file, for manual download. */
    String pageUrl;
    /** Project name, or empty if unknown. */
    String projectName;
    /** Project author names, comma separated, or empty if unknown. */
    String authors;
    /** Project website URL, or empty if unknown. */
    String websiteUrl;
}
