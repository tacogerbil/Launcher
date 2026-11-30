package com.skcraft.launcher.creator.branding.packages;

import org.junit.Test;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class PackageLayoutTest {

    private static List<String> paths(List<PackageEntry> entries) {
        List<String> out = new ArrayList<>();
        for (PackageEntry e : entries) {
            out.add(e.getPath());
        }
        return out;
    }

    @Test
    public void folderNamesAreSafe() {
        assertEquals("Aj's Cobbleverse", PackageLayout.folderName("Aj's Cobbleverse"));
        assertEquals("a b", PackageLayout.folderName("a/b"));
        assertEquals("Launcher", PackageLayout.folderName("  ?*  "));
        assertEquals("Launcher", PackageLayout.folderName(null));
    }

    @Test
    public void windowsPackageHasExeNotScript() {
        List<PackageEntry> e = PackagePlan.fixedEntries(PackagePlatform.WINDOWS, "My Pack", "My Pack",
                new File("b.jar"), new byte[]{1});
        assertEquals(java.util.Arrays.asList("My Pack/", "My Pack/portable.txt", "My Pack/bootstrap.jar",
                "My Pack/README.txt", "My Pack/My Pack.exe"), paths(e));
    }

    @Test
    public void linuxPackageHasExecutableScript() {
        List<PackageEntry> e = PackagePlan.fixedEntries(PackagePlatform.LINUX, "Pack", "Pack",
                new File("b.jar"), null);
        PackageEntry script = e.get(e.size() - 1);
        assertEquals("Pack/start.sh", script.getPath());
        assertEquals(0755, script.getMode());
        assertTrue(new String(script.getContent()).contains("exec ./java/bin/java -jar bootstrap.jar"));
        assertEquals(0644, e.get(2).getMode());
        assertTrue(e.get(1).getContent().length == 0);
    }

    @Test
    public void readmeExplainsEachPlatform() {
        String win = PackageLayout.readme(PackagePlatform.WINDOWS, "Pack", "Pack");
        String lin = PackageLayout.readme(PackagePlatform.LINUX, "Pack", "Pack");
        assertTrue(win.contains("Pack.exe") && win.contains("Program Files") && win.contains("delete this folder"));
        assertTrue(lin.contains("Non-Steam Game") && lin.contains("start.sh"));
        assertFalse(win.contains("Non-Steam"));
    }

    @Test
    public void archiveNamesFollowEdition() {
        assertEquals("Pack-windows.zip", PackagePlatform.WINDOWS.archiveName("Pack"));
        assertEquals("Pack-classic-linux.tar.gz", PackagePlatform.LINUX.archiveName("Pack-classic"));
    }
}
