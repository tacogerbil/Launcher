package com.skcraft.launcher.creator.branding;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

import org.apache.commons.io.IOUtils;

/** Rewrites a jar as a zip stream: copies every entry, swapping the ones named in a map of edits. */
public final class JarPatcher {

    private static final Pattern SIGNATURE = Pattern.compile("META-INF/[^/]+\\.(SF|RSA|DSA)", Pattern.CASE_INSENSITIVE);

    private JarPatcher() {
    }

    /** Lists the names of all entries in a jar. */
    public static Set<String> entryNames(InputStream jar) throws IOException {
        Set<String> names = new LinkedHashSet<>();
        try (ZipInputStream in = new ZipInputStream(jar)) {
            ZipEntry entry;
            while ((entry = in.getNextEntry()) != null) {
                names.add(entry.getName());
            }
        }
        return names;
    }

    /**
     * Copies {@code jar} to {@code target}, applying {@code edits} (entry name to a function of the old bytes) and
     * dropping signature files, which the edits would invalidate.
     *
     * @throws BrandingException if an edit names an entry the jar does not contain
     */
    public static void patch(InputStream jar, OutputStream target, Map<String, UnaryOperator<byte[]>> edits)
            throws IOException, BrandingException {
        Set<String> remaining = new LinkedHashSet<>(edits.keySet());
        try (ZipInputStream in = new ZipInputStream(jar); ZipOutputStream out = new ZipOutputStream(target)) {
            ZipEntry entry;
            while ((entry = in.getNextEntry()) != null) {
                if (SIGNATURE.matcher(entry.getName()).matches()) {
                    continue;
                }
                copyEntry(in, out, entry, edits.get(entry.getName()));
                remaining.remove(entry.getName());
            }
        }
        if (!remaining.isEmpty()) {
            throw new BrandingException("The launcher template is missing expected files: " + remaining);
        }
    }

    private static void copyEntry(ZipInputStream in, ZipOutputStream out, ZipEntry source, UnaryOperator<byte[]> edit)
            throws IOException {
        ZipEntry copy = new ZipEntry(source.getName());
        copy.setTime(source.getTime());
        out.putNextEntry(copy);
        if (!source.isDirectory()) {
            byte[] data = IOUtils.toByteArray(in);
            out.write(edit == null ? data : edit.apply(data));
        }
        out.closeEntry();
    }
}
