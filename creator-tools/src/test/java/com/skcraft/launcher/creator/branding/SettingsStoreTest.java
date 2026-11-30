package com.skcraft.launcher.creator.branding;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;

import static org.junit.Assert.*;

public class SettingsStoreTest {

    @Rule
    public TemporaryFolder temp = new TemporaryFolder();

    @Test
    public void roundTripsSettingsIncludingLastImageDir() throws Exception {
        File file = new File(temp.newFolder(".skcraft"), "creator-settings.json");
        SettingsStore store = new SettingsStore(file);
        BrandingSettings settings = new BrandingSettings();
        settings.setSiteUrl("https://example.test");
        settings.setLastImageDir("/pictures");
        store.save(settings);

        BrandingSettings loaded = store.load("unused");
        assertEquals("https://example.test", loaded.getSiteUrl());
        assertEquals("/pictures", loaded.getLastImageDir());
    }

    @Test
    public void saveCreatesFolderAndLeavesNoTempFile() throws Exception {
        File dir = new File(temp.getRoot(), "new-folder");
        File file = new File(dir, "creator-settings.json");
        new SettingsStore(file).save(new BrandingSettings());

        assertTrue(file.isFile());
        assertArrayEquals(new String[] {"creator-settings.json"}, dir.list());
    }

    @Test
    public void missingFileLoadsDefaultSiteUrl() throws Exception {
        SettingsStore store = new SettingsStore(new File(temp.getRoot(), "absent.json"));
        assertEquals("https://default.test", store.load("https://default.test").getSiteUrl());
    }
}
