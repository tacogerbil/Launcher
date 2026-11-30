package com.skcraft.launcher.creator.importer;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import static org.junit.Assert.*;

public class ManifestParserTest {

    static String resource(String name) throws IOException {
        try {
            return new String(Files.readAllBytes(Paths.get(ManifestParserTest.class.getResource("/importer/" + name).toURI())),
                    StandardCharsets.UTF_8);
        } catch (java.net.URISyntaxException e) {
            throw new IOException(e);
        }
    }

    @Test
    public void parsesCurseForge() throws Exception {
        ImportPlan plan = ManifestParser.parse(resource("curseforge-manifest.json"));
        assertEquals(PackFormat.CURSEFORGE, plan.getFormat());
        assertEquals("1.20.1", plan.getMinecraftVersion());
        assertEquals(LoaderSpec.Type.FORGE, plan.getLoader().getType());
        assertEquals("47.4.0", plan.getLoader().getVersion());
        assertEquals(4, plan.getCurseRefs().size());
        assertEquals(4, plan.getManifestFileCount());
        assertFalse(plan.getCurseRefs().get(1).isRequired());
        assertEquals("Deceased Craft: Test 5.10.16", plan.getTitle());
        assertEquals("deceased-craft-test", plan.getSlug());
        assertEquals("https://maven.minecraftforge.net/net/minecraftforge/forge/1.20.1-47.4.0/forge-1.20.1-47.4.0-installer.jar",
                plan.getLoader().getDownloadUrl());
        assertEquals("overrides", plan.getOverrideDirs().get(0));
    }

    @Test
    public void parsesModrinth() throws Exception {
        ImportPlan plan = ManifestParser.parse(resource("modrinth.index.json"));
        assertEquals(PackFormat.MODRINTH, plan.getFormat());
        assertEquals(LoaderSpec.Type.FABRIC, plan.getLoader().getType());
        assertEquals("0.18.4", plan.getLoader().getVersion());
        assertEquals(3, plan.getManifestFileCount());
        assertEquals(2, plan.getDownloads().size());
        assertEquals(1, plan.getSkipped().size());
        assertEquals("aaaa", plan.getDownloads().get(0).getSha1());
        assertFalse(plan.getDownloads().get(1).isRequired());
        assertEquals("fabric-loader-0.18.4.jar", plan.getLoader().getFileName());
    }

    @Test(expected = ImportException.class)
    public void rejectsEscapingModrinthPath() throws Exception {
        ManifestParser.parse(resource("modrinth.index.json").replace("mods/a.jar", "../../evil.jar"));
    }

    @Test(expected = ImportException.class)
    public void rejectsUnknownLoader() throws Exception {
        ManifestParser.parse(resource("curseforge-manifest.json").replace("forge-47.4.0", "liteloader-1.0"));
    }

    @Test(expected = ImportException.class)
    public void rejectsUnknownFormat() throws Exception {
        ManifestParser.parse("{\"hello\":1}");
    }

    @Test
    public void safeRelativeRejectsBadPaths() {
        for (String bad : new String[] {"/etc/passwd", "a/../b", "C:/x", "", "a//b"}) {
            try {
                PackPaths.safeRelative(bad);
                fail("accepted " + bad);
            } catch (ImportException expected) {
                // ok
            }
        }
    }
}
