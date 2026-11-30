package com.skcraft.launcher.creator.branding.packages;

import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream;
import org.apache.commons.compress.archivers.zip.ZipArchiveEntry;
import org.apache.commons.compress.archivers.zip.ZipArchiveOutputStream;
import org.apache.commons.compress.compressors.gzip.GzipCompressorOutputStream;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Writes package entries to a {@code .zip} or a {@code .tar.gz} (which keeps unix modes and symlinks). */
public final class ArchiveWriter {

    private ArchiveWriter() {
    }

    /**
     * Write a zip. Symlink entries must already be resolved (see {@link RuntimeTree}).
     *
     * @param target file to create
     * @param entries what to store
     * @throws IOException on disk errors
     */
    public static void writeZip(Path target, List<PackageEntry> entries) throws IOException {
        try (ZipArchiveOutputStream zip = new ZipArchiveOutputStream(
                new BufferedOutputStream(Files.newOutputStream(target)))) {
            zip.setLevel(9);
            for (PackageEntry e : entries) {
                if (e.getKind() == PackageEntry.Kind.SYMLINK) {
                    throw new IOException("Zip packages cannot hold symlinks: " + e.getPath());
                }
                ZipArchiveEntry z = new ZipArchiveEntry(e.getPath());
                z.setUnixMode((e.getKind() == PackageEntry.Kind.DIRECTORY ? 040000 : 0100000) | e.getMode());
                zip.putArchiveEntry(z);
                if (e.getKind() == PackageEntry.Kind.FILE) {
                    copyContent(e, zip);
                }
                zip.closeArchiveEntry();
            }
        }
    }

    /**
     * Write a gzip-compressed tar with each entry's unix mode and symlinks.
     *
     * @param target file to create
     * @param entries what to store
     * @throws IOException on disk errors
     */
    public static void writeTarGz(Path target, List<PackageEntry> entries) throws IOException {
        try (TarArchiveOutputStream tar = new TarArchiveOutputStream(new GzipCompressorOutputStream(
                new BufferedOutputStream(Files.newOutputStream(target))))) {
            tar.setLongFileMode(TarArchiveOutputStream.LONGFILE_POSIX);
            tar.setBigNumberMode(TarArchiveOutputStream.BIGNUMBER_POSIX);
            for (PackageEntry e : entries) {
                writeTarEntry(tar, e);
            }
        }
    }

    private static void writeTarEntry(TarArchiveOutputStream tar, PackageEntry e) throws IOException {
        if (e.getKind() == PackageEntry.Kind.SYMLINK) {
            TarArchiveEntry t = new TarArchiveEntry(e.getPath(), TarArchiveEntry.LF_SYMLINK);
            t.setLinkName(e.getLinkTarget());
            t.setMode(e.getMode());
            tar.putArchiveEntry(t);
            tar.closeArchiveEntry();
            return;
        }
        TarArchiveEntry t = new TarArchiveEntry(e.getPath());
        t.setMode(e.getMode());
        if (e.getKind() == PackageEntry.Kind.FILE) {
            t.setSize(e.getContent() != null ? e.getContent().length : Files.size(e.getSource().toPath()));
        }
        tar.putArchiveEntry(t);
        if (e.getKind() == PackageEntry.Kind.FILE) {
            copyContent(e, tar);
        }
        tar.closeArchiveEntry();
    }

    private static void copyContent(PackageEntry e, OutputStream out) throws IOException {
        if (e.getContent() != null) {
            out.write(e.getContent());
        } else {
            Files.copy(e.getSource().toPath(), out);
        }
    }
}
