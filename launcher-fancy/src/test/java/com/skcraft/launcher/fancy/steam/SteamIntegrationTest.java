package com.skcraft.launcher.fancy.steam;

import com.skcraft.launcher.fancy.steam.BinaryVdf.VdfEntry;
import com.skcraft.launcher.fancy.steam.BinaryVdf.VdfMap;
import com.skcraft.launcher.fancy.steam.SteamDiscovery.SteamPlatform;
import com.skcraft.launcher.fancy.steam.SteamIntegration.ProbeResult;
import com.skcraft.launcher.fancy.steam.SteamIntegration.ToggleState;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class SteamIntegrationTest {

    @Rule
    public final TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void fullAddAndRemoveLifecycleWithArtAndBackupsInTempDir() throws IOException {
        Path home = tmp.newFolder("home").toPath();
        Path portable = tmp.newFolder("MyPack").toPath();
        Files.write(portable.resolve("portable.txt"), new byte[0]);
        Files.write(portable.resolve("start.sh"), "#!/bin/sh\n".getBytes(StandardCharsets.UTF_8));

        Path steamDir = home.resolve(".local/share/Steam");
        Path userDir = steamDir.resolve("userdata/424242");
        Files.createDirectories(userDir.resolve("config"));
        Files.createDirectories(steamDir.resolve("config"));
        long steamId64 = LoginUsersParser.STEAM_ID_64_OFFSET + 424242L;
        Files.write(steamDir.resolve("config/loginusers.vdf"),
                ("\"users\" { \"" + steamId64 + "\" { \"MostRecent\" \"1\" } }").getBytes(StandardCharsets.UTF_8));

        FakeSteamProcess fakeProcess = new FakeSteamProcess(false, 0);
        AtomicInteger second = new AtomicInteger(10);
        SteamIntegration svc = new SteamIntegration(
                fakeProcess,
                () -> LocalDateTime.of(2026, 12, 5, 10, 0, second.getAndIncrement()),
                ms -> {});

        ProbeResult initial = svc.probe(portable, portable, "Linux", Collections.emptyMap(), home);
        assertEquals(ToggleState.AVAILABLE_NOT_ADDED, initial.state);
        assertNotNull(initial.context);

        BufferedImage icon = solidImage(64, 64, Color.GREEN);
        BufferedImage bg = solidImage(1280, 720, Color.DARK_GRAY);
        assertTrue(svc.addToSteam(initial.context, "TacoGerbil Launcher", icon, bg, () -> true, () -> false));

        ProbeResult afterAdd = svc.probe(portable, portable, "Linux", Collections.emptyMap(), home);
        assertEquals(ToggleState.AVAILABLE_ADDED, afterAdd.state);
        assertTrue(Files.isRegularFile(initial.context.portableIconFile));

        VdfMap written = SteamFiles.readShortcuts(initial.context.shortcutsFile);
        VdfMap entry = SteamShortcuts.findShortcut(written, portable.resolve("start.sh").toString(), false);
        assertNotNull(entry);
        String unsignedId = SteamShortcuts.unsignedAppId(entry.getIntIgnoreCase("appid"));
        for (String name : SteamArtGeometry.gridFileNames(unsignedId)) {
            assertTrue("Missing grid art: " + name, Files.isRegularFile(initial.context.gridDir.resolve(name)));
        }

        // Write 4 more times to verify rolling backups cap at 3.
        for (int i = 0; i < 4; i++) {
            SteamFiles.writeShortcutsWithBackup(initial.context.shortcutsFile, written,
                    LocalDateTime.of(2026, 12, 5, 10, 1, 10 + i));
        }
        assertEquals(3, countBackups(initial.context.shortcutsFile.getParent()));

        assertTrue(svc.removeFromSteam(initial.context, () -> true, () -> false));
        ProbeResult afterRemove = svc.probe(portable, portable, "Linux", Collections.emptyMap(), home);
        assertEquals(ToggleState.AVAILABLE_NOT_ADDED, afterRemove.state);
        assertFalse(Files.exists(initial.context.portableIconFile));
        for (String name : SteamArtGeometry.gridFileNames(unsignedId)) {
            assertFalse("Grid art not removed: " + name, Files.exists(initial.context.gridDir.resolve(name)));
        }
    }

    @Test
    public void respectsSteamRestartPrompt() throws IOException {
        ProbeResult probe = createLinuxSteamFixture("home2", "Pack2");

        // 1. User declines restart: nothing changes, no shutdown/start called.
        FakeSteamProcess declinedProc = new FakeSteamProcess(true, 1);
        SteamIntegration declinedSvc = new SteamIntegration(declinedProc, LocalDateTime::now, ms -> {});
        assertFalse(declinedSvc.addToSteam(probe.context, "Pack2", null, null, () -> false, () -> false));
        assertEquals(0, declinedProc.shutdownCalls);
        assertEquals(0, declinedProc.forceKillCalls);
        assertEquals(0, declinedProc.startCalls);
        assertFalse(Files.exists(probe.context.shortcutsFile));

        // 2. User accepts restart and Steam exits cleanly: shutdown -> wait -> write -> start.
        FakeSteamProcess acceptedProc = new FakeSteamProcess(true, 2);
        SteamIntegration acceptedSvc = new SteamIntegration(acceptedProc, LocalDateTime::now, ms -> {});
        assertTrue(acceptedSvc.addToSteam(probe.context, "Pack2", null, null, () -> true, () -> false));
        assertEquals(1, acceptedProc.shutdownCalls);
        assertEquals(0, acceptedProc.forceKillCalls);
        assertEquals(1, acceptedProc.startCalls);
        assertTrue(Files.isRegularFile(probe.context.shortcutsFile));
    }

    @Test
    public void forceCloseConfirmedWritesAndRestartsSteam() throws IOException {
        ProbeResult probe = createLinuxSteamFixture("homeForceYes", "PackForceYes");
        FakeSteamProcess proc = new FakeSteamProcess(true, Integer.MAX_VALUE, 1, false);
        SteamIntegration svc = new SteamIntegration(proc, LocalDateTime::now, ms -> {});

        assertTrue(svc.addToSteam(probe.context, "PackForceYes", null, null, () -> true, () -> true));
        assertEquals(1, proc.shutdownCalls);
        assertEquals(1, proc.forceKillCalls);
        assertEquals(1, proc.startCalls);
        assertTrue(Files.isRegularFile(probe.context.shortcutsFile));
    }

    @Test
    public void forceCloseDeclinedWritesNothingAndReturnsFalse() throws IOException {
        ProbeResult probe = createLinuxSteamFixture("homeForceNo", "PackForceNo");
        FakeSteamProcess proc = new FakeSteamProcess(true, Integer.MAX_VALUE, 0, false);
        SteamIntegration svc = new SteamIntegration(proc, LocalDateTime::now, ms -> {});

        assertFalse(svc.addToSteam(probe.context, "PackForceNo", null, null, () -> true, () -> false));
        assertEquals(1, proc.shutdownCalls);
        assertEquals(0, proc.forceKillCalls);
        assertEquals(0, proc.startCalls);
        assertFalse(Files.exists(probe.context.shortcutsFile));
    }

    @Test
    public void forceCloseFailureThrowsIoExceptionAndWritesNothing() throws IOException {
        ProbeResult probe = createLinuxSteamFixture("homeForceFail", "PackForceFail");

        // 1. Steam still running after 10s force-kill wait.
        FakeSteamProcess unkillable = new FakeSteamProcess(true, Integer.MAX_VALUE, -1, false);
        SteamIntegration unkillableSvc = new SteamIntegration(unkillable, LocalDateTime::now, ms -> {});
        try {
            unkillableSvc.addToSteam(probe.context, "PackForceFail", null, null, () -> true, () -> true);
            fail("Expected IOException when Steam remains running after forceKill");
        } catch (IOException expected) {
            assertEquals("Steam could not be closed.", expected.getMessage());
        }
        assertEquals(1, unkillable.forceKillCalls);
        assertEquals(0, unkillable.startCalls);
        assertFalse(Files.exists(probe.context.shortcutsFile));

        // 2. forceKill command itself fails with IOException.
        FakeSteamProcess throwingProc = new FakeSteamProcess(true, Integer.MAX_VALUE, -1, true);
        SteamIntegration throwingSvc = new SteamIntegration(throwingProc, LocalDateTime::now, ms -> {});
        try {
            throwingSvc.addToSteam(probe.context, "PackForceFail", null, null, () -> true, () -> true);
            fail("Expected IOException when forceKill throws");
        } catch (IOException expected) {
            assertEquals("pkill failed", expected.getMessage());
        }
        assertEquals(1, throwingProc.forceKillCalls);
        assertEquals(0, throwingProc.startCalls);
        assertFalse(Files.exists(probe.context.shortcutsFile));
    }

    private ProbeResult createLinuxSteamFixture(String homeName, String packName) throws IOException {
        Path home = tmp.newFolder(homeName).toPath();
        Path portable = tmp.newFolder(packName).toPath();
        Files.write(portable.resolve("portable.txt"), new byte[0]);
        Files.write(portable.resolve("start.sh"), "#!/bin/sh\n".getBytes(StandardCharsets.UTF_8));
        Files.createDirectories(home.resolve(".steam/steam/userdata/999/config"));
        SteamIntegration probeSvc = new SteamIntegration(new FakeSteamProcess(false, 0), LocalDateTime::now, ms -> {});
        return probeSvc.probe(portable, portable, "Linux", Collections.emptyMap(), home);
    }

    @Test
    public void probeReturnsLaunchedFromSteamOrHiddenAppropriately() throws IOException {
        Path home = tmp.newFolder("home3").toPath();
        Path nonPortable = tmp.newFolder("NotPortable").toPath();
        SteamIntegration svc = new SteamIntegration(new FakeSteamProcess(false, 0), LocalDateTime::now, ms -> {});

        assertEquals(ToggleState.LAUNCHED_FROM_STEAM,
                svc.probe(nonPortable, nonPortable, "Linux",
                        Collections.singletonMap("SteamAppId", "123"), home).state);
        assertEquals(ToggleState.HIDDEN,
                svc.probe(nonPortable, nonPortable, "Mac OS X",
                        Collections.singletonMap("SteamAppId", "123"), home).state);
        assertEquals(ToggleState.HIDDEN,
                svc.probe(nonPortable, nonPortable, "Linux", Collections.emptyMap(), home).state);
    }

    private static int countBackups(Path configDir) throws IOException {
        int count = 0;
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(configDir, "shortcuts.vdf.bak-*")) {
            for (Path ignored : stream) {
                count++;
            }
        }
        return count;
    }

    private static BufferedImage solidImage(int w, int h, Color color) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, w, h);
        g.dispose();
        return img;
    }

    private static final class FakeSteamProcess implements SteamProcess {
        private boolean running;
        private int pollsUntilExit;
        private int pollsAfterForceKill;
        private final boolean forceKillThrows;
        int shutdownCalls;
        int forceKillCalls;
        int startCalls;

        FakeSteamProcess(boolean initiallyRunning, int pollsUntilExit) {
            this(initiallyRunning, pollsUntilExit, 0, false);
        }

        FakeSteamProcess(boolean initiallyRunning, int pollsUntilExit,
                int pollsAfterForceKill, boolean forceKillThrows) {
            this.running = initiallyRunning;
            this.pollsUntilExit = pollsUntilExit;
            this.pollsAfterForceKill = pollsAfterForceKill;
            this.forceKillThrows = forceKillThrows;
        }

        @Override
        public String queryWindowsSteamPath() {
            return null;
        }

        @Override
        public boolean isRunning(Path steamDir, SteamPlatform platform) {
            if (forceKillCalls > 0 && running) {
                if (pollsAfterForceKill >= 0) {
                    if (pollsAfterForceKill == 0) {
                        running = false;
                    } else {
                        pollsAfterForceKill--;
                    }
                }
            } else if (shutdownCalls > 0 && running) {
                if (pollsUntilExit <= 0) {
                    running = false;
                } else {
                    pollsUntilExit--;
                }
            }
            return running;
        }

        @Override
        public void shutdown(Path steamDir, SteamPlatform platform) {
            shutdownCalls++;
        }

        @Override
        public void forceKill(Path steamDir, SteamPlatform platform) throws IOException {
            forceKillCalls++;
            if (forceKillThrows) {
                throw new IOException("pkill failed");
            }
        }

        @Override
        public void start(Path steamDir, SteamPlatform platform) {
            startCalls++;
            running = true;
        }
    }
}
