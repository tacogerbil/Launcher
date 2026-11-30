package com.skcraft.launcher.creator.importer;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.function.DoubleConsumer;
import java.util.function.Function;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Extracts a whole zip, refusing entries that would land outside the target (zip-slip). */
public final class SafeUnzip {

    private SafeUnzip() {
    }

    /**
     * Extracts every entry as-is. All entry names are checked before anything is written.
     *
     * @param zip the archive
     * @param target the folder to extract into (created if missing)
     * @param progress receives 0..1 after each entry
     * @return number of files extracted
     * @throws ImportException if an entry would escape the target
     * @throws IOException on read/write errors
     * @throws InterruptedException if the thread is interrupted (cancel)
     */
    public static int extract(File zip, File target, DoubleConsumer progress)
            throws ImportException, IOException, InterruptedException {
        return extract(zip, target, Function.identity(), progress);
    }

    /**
     * Extracts the entries the mapper accepts, to the path the mapper returns. Every mapped path is checked
     * before anything is written.
     *
     * @param zip the archive
     * @param target the folder to extract into (created if missing)
     * @param mapper entry name to relative destination path, or null to skip the entry
     * @param progress receives 0..1 after each entry
     * @return number of files extracted
     * @throws ImportException if a mapped path would escape the target
     * @throws IOException on read/write errors
     * @throws InterruptedException if the thread is interrupted (cancel)
     */
    public static int extract(File zip, File target, Function<String, String> mapper, DoubleConsumer progress)
            throws ImportException, IOException, InterruptedException {
        Path root = target.toPath().toAbsolutePath().normalize();
        try (ZipFile zf = new ZipFile(zip)) {
            List<ZipEntry> entries = new ArrayList<>();
            List<Path> outs = new ArrayList<>();
            for (Enumeration<? extends ZipEntry> e = zf.entries(); e.hasMoreElements(); ) {
                ZipEntry entry = e.nextElement();
                String mapped = mapper.apply(entry.getName());
                if (mapped != null) {
                    outs.add(resolve(root, mapped, entry.getName()));
                    entries.add(entry);
                }
            }
            Files.createDirectories(root);
            int files = 0;
            for (int i = 0; i < entries.size(); i++) {
                if (Thread.currentThread().isInterrupted()) {
                    throw new InterruptedException();
                }
                files += write(zf, entries.get(i), outs.get(i));
                progress.accept((i + 1) / (double) entries.size());
            }
            return files;
        }
    }

    private static Path resolve(Path root, String mapped, String entryName) throws ImportException {
        Path out = root.resolve(mapped).normalize();
        if (!out.startsWith(root)) {
            throw new ImportException("Unsafe path in the server pack zip: " + entryName);
        }
        return out;
    }

    private static int write(ZipFile zf, ZipEntry entry, Path out) throws IOException {
        if (entry.isDirectory()) {
            Files.createDirectories(out);
            return 0;
        }
        Files.createDirectories(out.getParent());
        try (InputStream in = zf.getInputStream(entry)) {
            Files.copy(in, out, StandardCopyOption.REPLACE_EXISTING);
        }
        return 1;
    }
}
