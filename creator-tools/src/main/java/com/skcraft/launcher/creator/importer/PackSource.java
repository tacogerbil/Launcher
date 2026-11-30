package com.skcraft.launcher.creator.importer;

import java.io.Closeable;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Enumeration;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * An input file chosen by the user: a pack archive (zip/.mrpack) or a bare manifest JSON. Detected by content.
 */
public class PackSource implements Closeable {

    private static final String[] MANIFEST_NAMES = {"modrinth.index.json", "manifest.json"};
    static final long MAX_MANIFEST_BYTES = 64L * 1024 * 1024;

    private final File file;
    private final ZipFile zip;

    private PackSource(File file, ZipFile zip) {
        this.file = file;
        this.zip = zip;
    }

    /**
     * Opens a file, deciding by its first bytes whether it is a zip archive or a bare manifest.
     *
     * @param file the file
     * @return the source; close it when done
     * @throws ImportException if the file cannot be read
     */
    public static PackSource open(File file) throws ImportException {
        try (InputStream in = Files.newInputStream(file.toPath())) {
            boolean isZip = in.read() == 'P' && in.read() == 'K';
            return new PackSource(file, isZip ? new ZipFile(file) : null);
        } catch (IOException e) {
            throw new ImportException("Cannot read " + file.getName() + ": " + e.getMessage(), e);
        }
    }

    /** @return true if this is a zip archive rather than a bare manifest */
    public boolean isArchive() {
        return zip != null;
    }

    /**
     * Reads and parses the manifest.
     *
     * @return the plan
     * @throws ImportException if there is no valid manifest
     */
    public ImportPlan readPlan() throws ImportException {
        try {
            if (zip == null) {
                if (file.length() > MAX_MANIFEST_BYTES) {
                    throw new ImportException(file.getName() + " is unreasonably large to be a manifest.");
                }
                return ManifestParser.parse(new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8));
            }
            for (String name : MANIFEST_NAMES) {
                ZipEntry entry = zip.getEntry(name);
                if (entry != null && !entry.isDirectory()) {
                    return ManifestParser.parse(readEntry(entry));
                }
            }
        } catch (IOException e) {
            throw new ImportException("Failed to read " + file.getName() + ": " + e.getMessage(), e);
        }
        throw new ImportException("No manifest.json or modrinth.index.json found at the top of " + file.getName() + ".");
    }

    private String readEntry(ZipEntry entry) throws IOException, ImportException {
        try (InputStream in = zip.getInputStream(entry)) {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            long total = 0;
            while ((n = in.read(buf)) > 0) {
                total += n;
                if (total > MAX_MANIFEST_BYTES) {
                    throw new ImportException(entry.getName() + " is unreasonably large.");
                }
                out.write(buf, 0, n);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    /**
     * Copies the override folders of the archive into the given src folder. Later folders win. Each entry must
     * resolve inside {@code srcDir}.
     *
     * @param dirs archive folder names, e.g. "overrides"
     * @param srcDir destination
     * @return number of files written
     * @throws ImportException if an entry escapes the destination or cannot be written
     */
    public int extractOverrides(List<String> dirs, File srcDir) throws ImportException {
        if (zip == null) {
            return 0;
        }
        int count = 0;
        try {
            for (String dir : dirs) {
                String prefix = dir + "/";
                Enumeration<? extends ZipEntry> entries = zip.entries();
                while (entries.hasMoreElements()) {
                    ZipEntry entry = entries.nextElement();
                    String name = entry.getName().replace('\\', '/');
                    if (name.startsWith(prefix) && name.length() > prefix.length()) {
                        count += extractEntry(entry, name.substring(prefix.length()), srcDir);
                    }
                }
            }
        } catch (IOException e) {
            throw new ImportException("Failed to extract overrides: " + e.getMessage(), e);
        }
        return count;
    }

    private int extractEntry(ZipEntry entry, String relative, File srcDir) throws IOException {
        File target = PackPaths.resolveInside(srcDir, relative);
        if (entry.isDirectory()) {
            target.mkdirs();
            return 0;
        }
        target.getParentFile().mkdirs();
        try (InputStream in = zip.getInputStream(entry); OutputStream out = Files.newOutputStream(target.toPath())) {
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
        }
        return 1;
    }

    @Override
    public void close() throws IOException {
        if (zip != null) {
            zip.close();
        }
    }
}
