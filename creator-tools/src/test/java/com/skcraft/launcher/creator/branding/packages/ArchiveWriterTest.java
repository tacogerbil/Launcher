package com.skcraft.launcher.creator.branding.packages;

import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream;
import org.apache.commons.compress.archivers.zip.ZipArchiveEntry;
import org.apache.commons.compress.archivers.zip.ZipFile;
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.BufferedInputStream;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class ArchiveWriterTest {

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private List<PackageEntry> sampleTree() throws Exception {
        Path root = tmp.newFolder("rt").toPath();
        Files.createDirectories(root.resolve("bin"));
        Files.write(root.resolve("bin/java"), "x".getBytes());
        Files.setPosixFilePermissions(root.resolve("bin/java"), PosixFilePermissions.fromString("rwxr-xr-x"));
        Files.write(root.resolve("release"), "JAVA_VERSION=\"17\"".getBytes());
        Files.setPosixFilePermissions(root.resolve("release"), PosixFilePermissions.fromString("rw-r--r--"));
        Files.createSymbolicLink(root.resolve("LICENSE"), java.nio.file.Paths.get("release"));
        List<PackageEntry> all = new ArrayList<>(PackagePlan.fixedEntries(PackagePlatform.LINUX, "P", "P",
                tmp.newFile("b.jar"), null));
        all.addAll(RuntimeTree.entries(root, "P", true));
        return all;
    }

    @Test
    public void tarKeepsExecBitsAndSymlinks() throws Exception {
        File out = tmp.newFile("p.tar.gz");
        ArchiveWriter.writeTarGz(out.toPath(), sampleTree());
        Map<String, TarArchiveEntry> seen = new HashMap<>();
        try (TarArchiveInputStream in = new TarArchiveInputStream(new GzipCompressorInputStream(
                new BufferedInputStream(Files.newInputStream(out.toPath()))))) {
            TarArchiveEntry e;
            while ((e = in.getNextTarEntry()) != null) {
                seen.put(e.getName(), e);
            }
        }
        assertEquals(0755, seen.get("P/start.sh").getMode() & 0777);
        assertEquals(0755, seen.get("P/java/bin/java").getMode() & 0777);
        assertEquals(0644, seen.get("P/java/release").getMode() & 0777);
        assertEquals(0644, seen.get("P/bootstrap.jar").getMode() & 0777);
        assertEquals("release", seen.get("P/java/LICENSE").getLinkName());
        assertEquals(true, seen.get("P/java/LICENSE").isSymbolicLink());
    }

    @Test
    public void zipResolvesSymlinksToFileCopies() throws Exception {
        Path root = tmp.newFolder("rt2").toPath();
        Files.write(root.resolve("release"), "abc".getBytes());
        Files.createSymbolicLink(root.resolve("LICENSE"), java.nio.file.Paths.get("release"));
        List<PackageEntry> all = new ArrayList<>(RuntimeTree.entries(root, "P", false));
        File out = tmp.newFile("p.zip");
        ArchiveWriter.writeZip(out.toPath(), all);
        try (ZipFile zip = new ZipFile(out)) {
            ZipArchiveEntry license = zip.getEntry("P/java/LICENSE");
            assertEquals(3, license.getSize());
            assertNull(zip.getEntry("P/java/missing"));
        }
    }
}
