package com.skcraft.launcher.creator.importer;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileOutputStream;
import java.util.Arrays;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.Assert.*;

public class PackSourceTest {

    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private File zip(String... namesAndContents) throws Exception {
        File f = tmp.newFile("pack.mrpack");
        try (ZipOutputStream out = new ZipOutputStream(new FileOutputStream(f))) {
            for (int i = 0; i < namesAndContents.length; i += 2) {
                out.putNextEntry(new ZipEntry(namesAndContents[i]));
                out.write(namesAndContents[i + 1].getBytes("UTF-8"));
                out.closeEntry();
            }
        }
        return f;
    }

    @Test
    public void readsManifestAndExtractsOverrides() throws Exception {
        File f = zip("modrinth.index.json", ManifestParserTest.resource("modrinth.index.json"),
                "overrides/config/a.toml", "1", "client-overrides/config/a.toml", "2", "server-overrides/x.txt", "3");
        File src = tmp.newFolder("src");
        try (PackSource source = PackSource.open(f)) {
            ImportPlan plan = source.readPlan();
            assertEquals(2, source.extractOverrides(plan.getOverrideDirs(), src));
        }
        assertEquals("2", new String(java.nio.file.Files.readAllBytes(new File(src, "config/a.toml").toPath())));
        assertFalse(new File(src, "x.txt").exists());
    }

    @Test
    public void detectsBareManifestByContent() throws Exception {
        File f = tmp.newFile("whatever.dat");
        java.nio.file.Files.write(f.toPath(), ManifestParserTest.resource("curseforge-manifest.json").getBytes("UTF-8"));
        try (PackSource source = PackSource.open(f)) {
            assertEquals(PackFormat.CURSEFORGE, source.readPlan().getFormat());
            assertEquals(0, source.extractOverrides(Arrays.asList("overrides"), tmp.newFolder("s2")));
        }
    }

    @Test
    public void blocksZipSlip() throws Exception {
        File f = zip("overrides/../../evil.txt", "x");
        try (PackSource source = PackSource.open(f)) {
            source.extractOverrides(Arrays.asList("overrides"), tmp.newFolder("src3"));
            fail("zip slip not caught");
        } catch (ImportException expected) {
            assertTrue(expected.getMessage().contains("outside"));
        }
        assertFalse(new File(tmp.getRoot(), "evil.txt").exists());
    }

    @Test
    public void oversizedManifestEntryIsRejectedByBytesRead() throws Exception {
        File f = tmp.newFile("big.zip");
        byte[] chunk = new byte[1024 * 1024];
        java.util.Arrays.fill(chunk, (byte) ' ');
        try (ZipOutputStream out = new ZipOutputStream(new FileOutputStream(f))) {
            out.putNextEntry(new ZipEntry("manifest.json"));
            for (long i = 0; i <= PackSource.MAX_MANIFEST_BYTES / chunk.length; i++) {
                out.write(chunk);
            }
            out.closeEntry();
        }
        try (PackSource source = PackSource.open(f)) {
            source.readPlan();
            fail("oversized manifest accepted");
        } catch (ImportException expected) {
            assertTrue(expected.getMessage(), expected.getMessage().contains("unreasonably large"));
        }
    }

    @Test
    public void oversizedBareManifestIsRejectedBeforeReading() throws Exception {
        File f = tmp.newFile("bare.json");
        try (java.io.RandomAccessFile raf = new java.io.RandomAccessFile(f, "rw")) {
            raf.setLength(PackSource.MAX_MANIFEST_BYTES + 1);
        }
        try (PackSource source = PackSource.open(f)) {
            source.readPlan();
            fail("oversized bare manifest accepted");
        } catch (ImportException expected) {
            assertTrue(expected.getMessage(), expected.getMessage().contains("unreasonably large"));
        }
    }
}
