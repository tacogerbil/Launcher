package com.skcraft.launcher.creator.branding.packages;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class WorkspaceVersionsTest {

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void readsDistinctVersionsOfAllPacks() throws Exception {
        File ws = tmp.getRoot();
        new File(ws, ".modpacks").mkdirs();
        Files.write(new File(ws, ".modpacks/workspace.json").toPath(),
                "{\"packs\":[{\"location\":\"a\"},{\"location\":\"b\"},{\"location\":\"c\"}]}".getBytes());
        for (String[] p : new String[][] {{"a", "1.20.1"}, {"b", "1.21.1"}, {"c", "1.20.1"}}) {
            new File(ws, p[0]).mkdirs();
            Files.write(new File(ws, p[0] + "/modpack.json").toPath(),
                    ("{\"gameVersion\":\"" + p[1] + "\"}").getBytes());
        }
        assertEquals(Arrays.asList("1.20.1", "1.21.1"), WorkspaceVersions.gameVersions(ws));
    }

    @Test
    public void noWorkspaceFileMeansNoVersions() throws Exception {
        assertTrue(WorkspaceVersions.gameVersions(tmp.getRoot()).isEmpty());
    }
}
