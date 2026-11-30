package com.skcraft.launcher.creator.importer;

import java.io.File;
import java.io.IOException;

/**
 * Validation helpers for paths and URLs that come from untrusted pack data.
 */
public final class PackPaths {

    private PackPaths() {
    }

    /**
     * Normalizes a manifest path to '/' separators and rejects anything that could leave the src folder.
     *
     * @param raw the path from the manifest
     * @return the normalized relative path
     * @throws ImportException if the path is empty, absolute, or contains '..' segments
     */
    public static String safeRelative(String raw) throws ImportException {
        if (raw == null || raw.trim().isEmpty()) {
            throw new ImportException("Pack contains a file with an empty path.");
        }
        String p = raw.replace('\\', '/');
        if (p.startsWith("/") || p.matches("^[A-Za-z]:.*") || p.indexOf('\0') >= 0) {
            throw new ImportException("Pack contains an unsafe absolute path: " + raw);
        }
        for (String segment : p.split("/", -1)) {
            if (segment.equals("..") || segment.isEmpty() || segment.equals(".")) {
                throw new ImportException("Pack contains an unsafe path: " + raw);
            }
        }
        return p;
    }

    /**
     * Ensures a URL is plain http(s).
     *
     * @param url the URL
     * @return the same URL
     * @throws ImportException if it is not http or https
     */
    public static String safeUrl(String url) throws ImportException {
        if (url == null || !(url.startsWith("https://") || url.startsWith("http://"))) {
            throw new ImportException("Pack contains a non-http(s) download URL: " + url);
        }
        return url;
    }

    /**
     * Resolves a relative path below a root and verifies the result stays inside it.
     *
     * @param root the root directory
     * @param relative the relative path
     * @return the resolved file
     * @throws IOException if the result would be outside the root
     */
    public static File resolveInside(File root, String relative) throws IOException {
        File file = new File(root, relative);
        String base = root.getCanonicalPath();
        String path = file.getCanonicalPath();
        if (!path.equals(base) && !path.startsWith(base + File.separator)) {
            throw new IOException("Entry outside target directory: " + relative);
        }
        return file;
    }
}
