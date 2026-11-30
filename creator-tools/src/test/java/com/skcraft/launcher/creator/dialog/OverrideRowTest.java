package com.skcraft.launcher.creator.dialog;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;

import static org.junit.Assert.assertEquals;

public class OverrideRowTest {

    @Rule
    public TemporaryFolder temp = new TemporaryFolder();

    @Test
    public void opensInRememberedFolderWhenItStillExists() throws Exception {
        File remembered = temp.newFolder("pictures");
        File home = temp.newFolder("home");
        assertEquals(remembered, OverrideRow.startFolder(remembered.getPath(), home));
    }

    @Test
    public void fallsBackToHomeWhenRememberedFolderIsGone() throws Exception {
        File home = temp.newFolder("home");
        File gone = new File(temp.getRoot(), "gone");
        assertEquals(home, OverrideRow.startFolder(gone.getPath(), home));
    }

    @Test
    public void blankOrMissingRememberedFolderFallsBackToHome() throws Exception {
        File home = temp.newFolder("home");
        assertEquals(home, OverrideRow.startFolder("", home));
        assertEquals(home, OverrideRow.startFolder("   ", home));
        assertEquals(home, OverrideRow.startFolder(null, home));
    }
}
