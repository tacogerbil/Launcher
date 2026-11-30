package com.skcraft.launcher.creator.branding;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import static org.junit.Assert.*;

public class ProfileStoreTest {

    @Rule
    public TemporaryFolder temp = new TemporaryFolder();

    private ProfileStore store;
    private File launcherDir;
    private File profileFile;

    @Before
    public void setUp() throws Exception {
        store = new ProfileStore(temp.newFolder("MyPack"));
        launcherDir = store.overridesDir().getParentFile();
        profileFile = new File(launcherDir, "launcher-profile.json");
    }

    @Test
    public void roundTripsProfile() throws Exception {
        BrandingProfile profile = BrandingProfile.defaultsFor("MyPack");
        profile.setDisplayName("Aj's Pack");
        store.save(profile);
        assertEquals("Aj's Pack", store.load("MyPack").getDisplayName());
    }

    @Test
    public void saveLeavesNoTempFile() throws Exception {
        store.save(BrandingProfile.defaultsFor("MyPack"));
        assertTrue(profileFile.isFile());
        assertFalse(new File(launcherDir, "launcher-profile.json.tmp").exists());
    }

    @Test
    public void emptyFileLoadsDefaultsAndKeepsBrokenCopy() throws Exception {
        write("");
        assertEquals("MyPack", store.load("MyPack").getDisplayName());
        assertFalse(profileFile.exists());
        assertBrokenCopyKept("");
    }

    @Test
    public void garbageFileLoadsDefaultsAndKeepsBrokenCopy() throws Exception {
        write("{ not json");
        assertEquals("MyPack", store.load("MyPack").getDisplayName());
        assertFalse(profileFile.exists());
        assertBrokenCopyKept("{ not json");
    }

    @Test
    public void missingFileLoadsDefaultsWithoutSideEffects() throws Exception {
        assertEquals("MyPack", store.load("MyPack").getDisplayName());
        assertFalse(profileFile.exists());
    }

    private void write(String text) throws IOException {
        assertTrue(launcherDir.isDirectory() || launcherDir.mkdirs());
        Files.write(profileFile.toPath(), text.getBytes(StandardCharsets.UTF_8));
    }

    private void assertBrokenCopyKept(String expectedContent) throws IOException {
        File[] broken = launcherDir.listFiles((dir, name) -> name.startsWith("launcher-profile.json.broken-"));
        assertNotNull(broken);
        assertEquals(1, broken.length);
        assertEquals(expectedContent, new String(Files.readAllBytes(broken[0].toPath()), StandardCharsets.UTF_8));
    }
}
