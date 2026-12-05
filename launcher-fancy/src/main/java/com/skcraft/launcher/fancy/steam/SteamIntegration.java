package com.skcraft.launcher.fancy.steam;

import com.skcraft.launcher.fancy.steam.BinaryVdf.VdfMap;
import com.skcraft.launcher.fancy.steam.SteamDiscovery.PortableTarget;
import com.skcraft.launcher.fancy.steam.SteamDiscovery.SteamPlatform;
import com.skcraft.launcher.fancy.steam.SteamShortcuts.RemoveResult;
import com.skcraft.launcher.fancy.steam.SteamShortcuts.ShortcutSpec;
import com.skcraft.launcher.fancy.steam.SteamShortcuts.UpsertResult;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * Orchestrates Steam discovery, shortcut add/remove, backup, art generation, and Steam restart.
 * All external boundaries (process control, clock, sleep, confirmation prompt) are injectable for testing.
 */
public final class SteamIntegration {

    public static final long SHUTDOWN_TIMEOUT_MS = SteamShutdown.SHUTDOWN_TIMEOUT_MS;
    public static final long FORCE_KILL_TIMEOUT_MS = SteamShutdown.FORCE_KILL_TIMEOUT_MS;
    public static final long POLL_INTERVAL_MS = SteamShutdown.POLL_INTERVAL_MS;

    private final SteamProcess process;
    private final Supplier<LocalDateTime> clock;
    private final SteamShutdown shutdown;

    public SteamIntegration(SteamProcess process) {
        this(process, LocalDateTime::now, Thread::sleep);
    }

    public SteamIntegration(SteamProcess process, Supplier<LocalDateTime> clock, Sleeper sleeper) {
        this.process = process;
        this.clock = clock;
        this.shutdown = new SteamShutdown(process, sleeper);
    }

    /** Startup toggle state resolved by {@link #probe}. */
    public enum ToggleState {
        HIDDEN,
        LAUNCHED_FROM_STEAM,
        AVAILABLE_ADDED,
        AVAILABLE_NOT_ADDED
    }

    /** Injectable sleep hook so shutdown-wait tests run without real wall-clock delays. */
    @FunctionalInterface
    public interface Sleeper {
        void sleep(long millis) throws InterruptedException;
    }

    /**
     * Probes the environment, portable package folder, Steam install, and {@code shortcuts.vdf}
     * to determine how the "Add to Steam" toggle should be displayed.
     */
    public ProbeResult probe(Path baseDir, Path userDir, String osName,
            Map<String, String> env, Path homeDir) {
        SteamPlatform platform = SteamDiscovery.detectPlatform(osName);
        if (platform == SteamPlatform.OTHER) {
            return ProbeResult.hidden();
        }
        if (SteamDiscovery.isLaunchedFromSteam(env)) {
            return ProbeResult.launchedFromSteam();
        }
        PortableTarget portable = resolvePortable(baseDir, userDir, platform);
        if (portable == null) {
            return ProbeResult.hidden();
        }
        Path steamDir = findSteamDir(platform, homeDir);
        if (steamDir == null) {
            return ProbeResult.hidden();
        }
        Path userDataDir = resolveUserDataDir(steamDir);
        if (userDataDir == null) {
            return ProbeResult.hidden();
        }
        SteamContext ctx = buildContext(platform, portable, steamDir, userDataDir);
        boolean added = isShortcutPresent(ctx);
        return new ProbeResult(added ? ToggleState.AVAILABLE_ADDED : ToggleState.AVAILABLE_NOT_ADDED, ctx);
    }

    /**
     * Adds (or updates) our launcher shortcut and grid art in Steam.
     *
     * @return true if added, false if Steam was running and the user declined to restart or force-close it
     */
    public boolean addToSteam(SteamContext ctx, String launcherTitle, BufferedImage icon,
            BufferedImage background, BooleanSupplier confirmRestart,
            BooleanSupplier confirmForceClose) throws IOException {
        SteamShutdown.Outcome outcome = shutdown.shutdownIfRunning(ctx, confirmRestart, confirmForceClose);
        if (outcome == SteamShutdown.Outcome.DECLINED) {
            return false;
        }
        try {
            VdfMap root = SteamFiles.readShortcuts(ctx.shortcutsFile);
            ShortcutSpec spec = new ShortcutSpec(
                    launcherTitle,
                    ctx.portable.executable.toAbsolutePath().toString(),
                    ctx.portable.portableDir.toAbsolutePath().toString(),
                    ctx.portableIconFile.toAbsolutePath().toString());
            UpsertResult res = SteamShortcuts.upsert(root, spec, ctx.isWindows());
            SteamFiles.writeShortcutsWithBackup(ctx.shortcutsFile, res.root, clock.get());
            SteamFiles.writeArt(ctx.gridDir, ctx.portableIconFile,
                    SteamShortcuts.unsignedAppId(res.appId), icon, background);
            return true;
        } finally {
            if (outcome == SteamShutdown.Outcome.STOPPED) {
                process.start(ctx.steamDir, ctx.platform);
            }
        }
    }

    /**
     * Removes only our launcher shortcut and its grid art from Steam.
     *
     * @return true if removed, false if Steam was running and the user declined to restart or force-close it
     */
    public boolean removeFromSteam(SteamContext ctx, BooleanSupplier confirmRestart,
            BooleanSupplier confirmForceClose) throws IOException {
        SteamShutdown.Outcome outcome = shutdown.shutdownIfRunning(ctx, confirmRestart, confirmForceClose);
        if (outcome == SteamShutdown.Outcome.DECLINED) {
            return false;
        }
        try {
            VdfMap root = SteamFiles.readShortcuts(ctx.shortcutsFile);
            RemoveResult res = SteamShortcuts.remove(
                    root, ctx.portable.executable.toAbsolutePath().toString(), ctx.isWindows());
            if (res.removed) {
                SteamFiles.writeShortcutsWithBackup(ctx.shortcutsFile, res.root, clock.get());
            }
            String unsignedId = res.removedAppId != null ? SteamShortcuts.unsignedAppId(res.removedAppId) : null;
            SteamFiles.removeArt(ctx.gridDir, ctx.portableIconFile, unsignedId);
            return true;
        } finally {
            if (outcome == SteamShutdown.Outcome.STOPPED) {
                process.start(ctx.steamDir, ctx.platform);
            }
        }
    }

    private PortableTarget resolvePortable(Path baseDir, Path userDir, SteamPlatform platform) {
        PortableTarget fromBase = SteamDiscovery.findPortableTarget(
                baseDir, platform, Files::isRegularFile, SteamFiles::listFilesQuietly);
        if (fromBase != null) {
            return fromBase;
        }
        if (userDir != null && !userDir.equals(baseDir)) {
            return SteamDiscovery.findPortableTarget(
                    userDir, platform, Files::isRegularFile, SteamFiles::listFilesQuietly);
        }
        return null;
    }

    private Path findSteamDir(SteamPlatform platform, Path homeDir) {
        List<Path> candidates = platform == SteamPlatform.WINDOWS
                ? SteamDiscovery.windowsSteamCandidates(process.queryWindowsSteamPath())
                : SteamDiscovery.linuxSteamCandidates(homeDir);
        for (Path candidate : candidates) {
            if (Files.isDirectory(candidate.resolve("userdata"))) {
                return candidate;
            }
        }
        return null;
    }

    private Path resolveUserDataDir(Path steamDir) {
        try {
            String loginUsers = SteamFiles.readTextIfPresent(steamDir.resolve("config").resolve("loginusers.vdf"));
            String mostRecent = LoginUsersParser.findMostRecentAccountId(loginUsers);
            List<Path> userDirs = SteamFiles.listSubdirectories(steamDir.resolve("userdata"));
            return SteamDiscovery.selectUserDataDir(userDirs, mostRecent, SteamIntegration::lastModifiedMs);
        } catch (IOException e) {
            return null;
        }
    }

    private boolean isShortcutPresent(SteamContext ctx) {
        try {
            VdfMap root = SteamFiles.readShortcuts(ctx.shortcutsFile);
            return SteamShortcuts.hasShortcut(
                    root, ctx.portable.executable.toAbsolutePath().toString(), ctx.isWindows());
        } catch (IOException e) {
            return false;
        }
    }

    private static SteamContext buildContext(SteamPlatform platform, PortableTarget portable,
            Path steamDir, Path userDataDir) {
        Path configDir = userDataDir.resolve("config");
        return new SteamContext(
                platform,
                portable,
                steamDir,
                userDataDir,
                configDir.resolve("shortcuts.vdf"),
                configDir.resolve("grid"),
                portable.portableDir.resolve("steam").resolve("icon.png"));
    }

    private static long lastModifiedMs(Path path) {
        try {
            return Files.getLastModifiedTime(path).toMillis();
        } catch (IOException e) {
            return 0L;
        }
    }

    /** Resolved paths for an active Steam integration target. */
    public static final class SteamContext {
        public final SteamPlatform platform;
        public final PortableTarget portable;
        public final Path steamDir;
        public final Path userDataDir;
        public final Path shortcutsFile;
        public final Path gridDir;
        public final Path portableIconFile;

        public SteamContext(SteamPlatform platform, PortableTarget portable, Path steamDir,
                Path userDataDir, Path shortcutsFile, Path gridDir, Path portableIconFile) {
            this.platform = platform;
            this.portable = portable;
            this.steamDir = steamDir;
            this.userDataDir = userDataDir;
            this.shortcutsFile = shortcutsFile;
            this.gridDir = gridDir;
            this.portableIconFile = portableIconFile;
        }

        public boolean isWindows() {
            return platform == SteamPlatform.WINDOWS;
        }
    }

    /** Result of {@link #probe}. */
    public static final class ProbeResult {
        public final ToggleState state;
        public final SteamContext context;

        public ProbeResult(ToggleState state, SteamContext context) {
            this.state = state;
            this.context = context;
        }

        public static ProbeResult hidden() {
            return new ProbeResult(ToggleState.HIDDEN, null);
        }

        public static ProbeResult launchedFromSteam() {
            return new ProbeResult(ToggleState.LAUNCHED_FROM_STEAM, null);
        }
    }
}
