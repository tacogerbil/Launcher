package com.skcraft.launcher.fancy;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.awt.Rectangle;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class FancySettingsStoreTest {

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void missingFileReturnsDefaults() {
        File missing = new File(tmp.getRoot(), FancySettingsStore.FILE_NAME);
        FancySettings settings = FancySettingsStore.load(missing);
        assertNull(settings.getFullscreen());
        assertTrue(settings.isDownloadUpdates());
        assertNull(settings.getSelectedPack());
        assertNull(settings.getWindowBounds());
    }

    @Test
    public void corruptFileReturnsDefaultsWithoutThrowing() throws Exception {
        File corrupt = tmp.newFile(FancySettingsStore.FILE_NAME);
        Files.write(corrupt.toPath(), "{not valid json!!!".getBytes(StandardCharsets.UTF_8));
        FancySettings settings = FancySettingsStore.load(corrupt);
        assertNull(settings.getFullscreen());
        assertTrue(settings.isDownloadUpdates());
        assertNull(settings.getSelectedPack());
        assertNull(settings.getWindowBounds());
    }

    @Test
    public void unknownFieldsAreIgnoredOnLoad() throws Exception {
        File file = tmp.newFile(FancySettingsStore.FILE_NAME);
        String json = "{\"fullscreen\":true,\"downloadUpdates\":false,\"selectedPack\":\"Cobbleverse\","
                + "\"x\":50,\"y\":60,\"width\":1200,\"height\":750,\"futureField\":123}";
        Files.write(file.toPath(), json.getBytes(StandardCharsets.UTF_8));
        FancySettings settings = FancySettingsStore.load(file);
        assertEquals(Boolean.TRUE, settings.getFullscreen());
        assertFalse(settings.isDownloadUpdates());
        assertEquals("Cobbleverse", settings.getSelectedPack());
        assertEquals(new Rectangle(50, 60, 1200, 750), settings.getWindowBounds());
    }

    @Test
    public void saveAndReloadRoundTripsAllFields() throws Exception {
        File file = new File(new File(tmp.getRoot(), "nested"), FancySettingsStore.FILE_NAME);
        FancySettings saved = new FancySettings();
        saved.setFullscreen(Boolean.FALSE);
        saved.setDownloadUpdates(false);
        saved.setSelectedPack("DeceasedCraft");
        saved.setWindowBounds(new Rectangle(120, 80, 1280, 800));
        FancySettingsStore.save(file, saved);

        FancySettings loaded = FancySettingsStore.load(file);
        assertEquals(saved, loaded);
        assertEquals(new Rectangle(120, 80, 1280, 800), loaded.getWindowBounds());
    }
}
