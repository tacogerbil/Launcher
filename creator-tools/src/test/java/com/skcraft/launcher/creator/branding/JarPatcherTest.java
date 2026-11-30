package com.skcraft.launcher.creator.branding;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.UnaryOperator;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class JarPatcherTest {

    private static byte[] tinyJar() throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            put(zip, "META-INF/MANIFEST.MF", "Manifest-Version: 1.0\n");
            put(zip, "META-INF/FOO.SF", "sig");
            put(zip, "com/skcraft/launcher/launcher.properties", "newsUrl=old\nversion=1\n");
            put(zip, "com/skcraft/launcher/icon.png", "OLDPNG");
            put(zip, "com/skcraft/launcher/sub/icon.png", "NESTED");
            put(zip, "other.txt", "same");
        }
        return bytes.toByteArray();
    }

    private static void put(ZipOutputStream zip, String name, String content) throws Exception {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes("ISO-8859-1"));
        zip.closeEntry();
    }

    private static Map<String, String> read(byte[] jar) throws Exception {
        Map<String, String> out = new LinkedHashMap<>();
        try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(jar))) {
            ZipEntry e;
            while ((e = in.getNextEntry()) != null) {
                ByteArrayOutputStream b = new ByteArrayOutputStream();
                byte[] buf = new byte[256];
                int n;
                while ((n = in.read(buf)) > 0) {
                    b.write(buf, 0, n);
                }
                out.put(e.getName(), b.toString("ISO-8859-1"));
            }
        }
        return out;
    }

    @Test
    public void swapsNamedEntriesCopiesRestAndDropsSignatures() throws Exception {
        Map<String, UnaryOperator<byte[]>> edits = new HashMap<>();
        edits.put("com/skcraft/launcher/icon.png", old -> "NEWPNG".getBytes());
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        JarPatcher.patch(new ByteArrayInputStream(tinyJar()), out, edits);
        Map<String, String> result = read(out.toByteArray());
        assertEquals("NEWPNG", result.get("com/skcraft/launcher/icon.png"));
        assertEquals("NESTED", result.get("com/skcraft/launcher/sub/icon.png"));
        assertEquals("same", result.get("other.txt"));
        assertEquals("Manifest-Version: 1.0\n", result.get("META-INF/MANIFEST.MF"));
        assertFalse(result.containsKey("META-INF/FOO.SF"));
    }

    @Test
    public void failsWhenAnEditedEntryIsMissing() throws Exception {
        Map<String, UnaryOperator<byte[]>> edits = new HashMap<>();
        edits.put("nope.txt", old -> old);
        try {
            JarPatcher.patch(new ByteArrayInputStream(tinyJar()), new ByteArrayOutputStream(), edits);
            fail();
        } catch (BrandingException expected) {
            assertTrue(expected.getMessage().contains("nope.txt"));
        }
    }

    @Test
    public void overridesReplaceOnlyTopLevelResourcesNamedLikeThem() throws Exception {
        java.util.Set<String> names = JarPatcher.entryNames(new ByteArrayInputStream(tinyJar()));
        Map<String, byte[]> overrides = new HashMap<>();
        overrides.put("icon.png", "MINE".getBytes());
        overrides.put("unknown.png", "X".getBytes());
        Map<String, UnaryOperator<byte[]>> edits = BrandingPlan.bootstrapEdits(
                BrandingProfile.defaultsFor("P"), new Edition(LauncherStyle.FANCY, true), "http://x", names, overrides);
        assertTrue(edits.containsKey("com/skcraft/launcher/icon.png"));
        assertFalse(edits.containsKey("com/skcraft/launcher/sub/icon.png"));
        assertFalse(edits.containsKey("com/skcraft/launcher/unknown.png"));
        assertArrayEquals("MINE".getBytes(), edits.get("com/skcraft/launcher/icon.png").apply(new byte[0]));
    }
}
