package com.skcraft.launcher.launch.runtime.download;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.Map;

/**
 * A runtime's file manifest: relative path to file/directory/link entry. Pure data plus
 * path-safety helpers; no I/O.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class RuntimeManifest {
    public Map<String, FileEntry> files = Collections.emptyMap();

    /** A single manifest entry. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class FileEntry {
        public String type;
        public boolean executable;
        public String target;
        public Downloads downloads;

        /** @return the uncompressed download, or null */
        public Download raw() {
            return downloads == null ? null : downloads.raw;
        }
    }

    /** Download variants. Only {@code raw} is used (the lzma one needs a decompressor). */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Downloads {
        public Download raw;
    }

    /** One downloadable blob. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Download {
        public String url;
        public String sha1;
        public long size;
    }

    /**
     * Parse a manifest and reject entries that cannot be installed safely.
     *
     * @param json raw manifest bytes
     * @return the manifest
     * @throws IOException if malformed or an entry escapes the install directory
     */
    public static RuntimeManifest parse(byte[] json) throws IOException {
        RuntimeManifest manifest = new ObjectMapper().readValue(json, RuntimeManifest.class);
        if (manifest.files == null || manifest.files.isEmpty()) {
            throw new IOException("Runtime manifest has no files");
        }
        for (Map.Entry<String, FileEntry> e : manifest.files.entrySet()) {
            FileEntry f = e.getValue();
            if (!isSafeRelative(e.getKey())) {
                throw new IOException("Unsafe path in runtime manifest: " + e.getKey());
            }
            if ("file".equals(f.type) && (f.raw() == null || f.raw().url == null || f.raw().sha1 == null)) {
                throw new IOException("Runtime manifest file without raw download: " + e.getKey());
            }
            if ("link".equals(f.type) && (f.target == null || !linkStaysInside(e.getKey(), f.target))) {
                throw new IOException("Unsafe link in runtime manifest: " + e.getKey());
            }
        }
        return manifest;
    }

    /** @return true if the path is relative and has no {@code ..} segments */
    static boolean isSafeRelative(String path) {
        if (path.isEmpty() || path.startsWith("/") || path.startsWith("\\") || path.contains(":")) {
            return false;
        }
        for (String part : path.split("[/\\\\]")) {
            if (part.equals("..")) {
                return false;
            }
        }
        return true;
    }

    /** @return true if a symlink at {@code path} pointing to {@code target} stays inside the root */
    static boolean linkStaysInside(String path, String target) {
        if (target.startsWith("/") || target.contains(":") || target.contains("\\")) {
            return false;
        }
        int depth = path.split("/").length - 1; // directories above the link
        for (String part : target.split("/")) {
            if (part.equals("..")) {
                depth--;
                if (depth < 0) {
                    return false;
                }
            } else if (!part.isEmpty() && !part.equals(".")) {
                depth++;
            }
        }
        return true;
    }

    /**
     * Where a component is installed so the existing finder picks it up:
     * {@code <baseDir>/runtime/<component>/<platformKey>/<component>}.
     */
    public static File installDir(File baseDir, String component, String platformKey) {
        return new File(new File(new File(new File(baseDir, "runtime"), component), platformKey), component);
    }
}
