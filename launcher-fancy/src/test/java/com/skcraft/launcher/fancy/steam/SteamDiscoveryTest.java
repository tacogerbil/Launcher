package com.skcraft.launcher.fancy.steam;

import com.skcraft.launcher.fancy.steam.SteamDiscovery.PortableTarget;
import com.skcraft.launcher.fancy.steam.SteamDiscovery.SteamPlatform;
import org.junit.Test;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class SteamDiscoveryTest {

    @Test
    public void detectsPlatformAndHidesMacOs() {
        assertEquals(SteamPlatform.WINDOWS, SteamDiscovery.detectPlatform("Windows 11"));
        assertEquals(SteamPlatform.LINUX, SteamDiscovery.detectPlatform("Linux"));
        assertEquals(SteamPlatform.OTHER, SteamDiscovery.detectPlatform("Mac OS X"));
        assertEquals(SteamPlatform.OTHER, SteamDiscovery.detectPlatform(null));
    }

    @Test
    public void detectsSteamLaunchEnvironmentVariables() {
        assertFalse(SteamDiscovery.isLaunchedFromSteam(Collections.emptyMap()));
        assertTrue(SteamDiscovery.isLaunchedFromSteam(Collections.singletonMap("SteamAppId", "12345")));
        assertTrue(SteamDiscovery.isLaunchedFromSteam(Collections.singletonMap("SteamGameId", "98765")));
        assertTrue(SteamDiscovery.isLaunchedFromSteam(Collections.singletonMap("SteamClientLaunch", "1")));
        assertFalse(SteamDiscovery.isLaunchedFromSteam(Collections.singletonMap("SteamAppId", "   ")));
    }

    @Test
    public void returnsLinuxSteamCandidatesForFakeHome() {
        Path home = Paths.get("/fake/home");
        List<Path> candidates = SteamDiscovery.linuxSteamCandidates(home);
        assertEquals(3, candidates.size());
        assertEquals(Paths.get("/fake/home/.steam/steam"), candidates.get(0));
        assertEquals(Paths.get("/fake/home/.local/share/Steam"), candidates.get(1));
        assertTrue(SteamDiscovery.isFlatpakSteam(candidates.get(2)));
    }

    @Test
    public void parsesWindowsRegistryOutputAndFallsBackToDefault() {
        String output = "\nHKEY_CURRENT_USER\\Software\\Valve\\Steam\n"
                + "    SteamPath    REG_SZ    d:/games/steam\n";
        assertEquals("d:\\games\\steam", SteamDiscovery.parseWindowsRegQuery(output));

        List<Path> candidates = SteamDiscovery.windowsSteamCandidates(output);
        assertEquals(2, candidates.size());
        assertEquals("d:\\games\\steam", candidates.get(0).toString());
        assertEquals(SteamDiscovery.WINDOWS_DEFAULT_STEAM, candidates.get(1).toString());
        assertNull(SteamDiscovery.parseWindowsRegQuery("ERROR: The system was unable to find the specified key"));
    }

    @Test
    public void selectsUserDataDirByMostRecentThenSingleThenNewest() {
        Path u1 = Paths.get("/steam/userdata/1001");
        Path u2 = Paths.get("/steam/userdata/2002");
        Path anon = Paths.get("/steam/userdata/0");
        Map<Path, Long> times = new HashMap<>();
        times.put(u1, 100L);
        times.put(u2, 500L);
        times.put(anon, 999L);

        assertEquals(u1, SteamDiscovery.selectUserDataDir(Arrays.asList(u1, u2, anon), "1001", times::get));
        assertEquals(u1, SteamDiscovery.selectUserDataDir(Arrays.asList(u1, anon), null, times::get));
        assertEquals(u2, SteamDiscovery.selectUserDataDir(Arrays.asList(u1, u2, anon), null, times::get));
    }

    @Test
    public void findsPortableTargetOnLinuxAndWindows() {
        Path linuxDir = Paths.get("/opt/MyPack");
        Set<Path> linuxFiles = new HashSet<>(Arrays.asList(
                linuxDir.resolve("portable.txt"),
                linuxDir.resolve("start.sh")));
        PortableTarget linuxTarget = SteamDiscovery.findPortableTarget(
                linuxDir, SteamPlatform.LINUX, linuxFiles::contains, p -> Collections.emptyList());
        assertNotNull(linuxTarget);
        assertEquals(linuxDir.resolve("start.sh"), linuxTarget.executable);

        Path winDir = Paths.get("C:/Packs/TacoPack");
        Set<Path> winFiles = new HashSet<>(Arrays.asList(
                winDir.resolve("portable.txt"),
                winDir.resolve("TacoPack.exe")));
        PortableTarget winTarget = SteamDiscovery.findPortableTarget(
                winDir, SteamPlatform.WINDOWS, winFiles::contains, p -> Collections.emptyList());
        assertNotNull(winTarget);
        assertEquals(winDir.resolve("TacoPack.exe"), winTarget.executable);

        assertNull(SteamDiscovery.findPortableTarget(
                linuxDir, SteamPlatform.LINUX, p -> false, p -> Collections.emptyList()));
        assertNull(SteamDiscovery.findPortableTarget(
                linuxDir, SteamPlatform.OTHER, linuxFiles::contains, p -> Collections.emptyList()));
    }
}
