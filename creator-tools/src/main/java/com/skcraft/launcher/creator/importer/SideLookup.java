package com.skcraft.launcher.creator.importer;

import java.io.IOException;
import java.util.Collection;
import java.util.Map;

/** Finds out whether mods work on a server; a seam so tests need no network. */
public interface SideLookup {

    /**
     * @param sha1s lowercase SHA-1 hashes of mod files
     * @return Modrinth {@code server_side} value ("required", "optional", "unsupported") by SHA-1, only for files Modrinth knows
     * @throws IOException on HTTP failure
     */
    Map<String, String> serverSides(Collection<String> sha1s) throws IOException;
}
