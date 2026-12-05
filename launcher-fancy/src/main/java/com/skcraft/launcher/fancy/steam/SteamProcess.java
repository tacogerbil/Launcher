package com.skcraft.launcher.fancy.steam;

import com.skcraft.launcher.fancy.steam.SteamDiscovery.SteamPlatform;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * OS process and Windows registry boundary for interacting with the Steam client.
 */
public interface SteamProcess {

    /** Queries the Windows registry for Steam's install path, or returns null if unavailable. */
    String queryWindowsSteamPath();

    /** Returns true if the Steam client process is currently running. */
    boolean isRunning(Path steamDir, SteamPlatform platform);

    /** Asks the running Steam client to shut down cleanly via {@code -shutdown}. */
    void shutdown(Path steamDir, SteamPlatform platform) throws IOException;

    /** Force-closes a running Steam client ({@code taskkill /IM steam.exe /F} or {@code pkill -x steam}). */
    void forceKill(Path steamDir, SteamPlatform platform) throws IOException;

    /** Starts the Steam client again (with {@code -silent} on Windows). */
    void start(Path steamDir, SteamPlatform platform) throws IOException;

    /** Real OS implementation using {@code reg}, {@code tasklist}, {@code pgrep}, and Steam's CLI flags. */
    final class SystemSteamProcess implements SteamProcess {

        private static final int QUERY_TIMEOUT_SECONDS = 5;

        @Override
        public String queryWindowsSteamPath() {
            try {
                CommandResult res = runAndCapture(Arrays.asList(
                        "reg", "query", "HKCU\\Software\\Valve\\Steam", "/v", "SteamPath"));
                return res.exitCode == 0 ? res.output : null;
            } catch (IOException | InterruptedException e) {
                return null;
            }
        }

        @Override
        public boolean isRunning(Path steamDir, SteamPlatform platform) {
            if (platform == SteamPlatform.WINDOWS) {
                return isWindowsSteamRunning();
            }
            if (platform == SteamPlatform.LINUX) {
                return isLinuxSteamRunning(steamDir);
            }
            return false;
        }

        @Override
        public void shutdown(Path steamDir, SteamPlatform platform) throws IOException {
            List<String> cmd = buildSteamCommand(steamDir, platform, "-shutdown");
            startDetached(cmd, platform);
        }

        @Override
        public void forceKill(Path steamDir, SteamPlatform platform) throws IOException {
            List<String> cmd;
            if (platform == SteamPlatform.WINDOWS) {
                cmd = Arrays.asList("taskkill", "/IM", "steam.exe", "/F");
            } else if (platform == SteamPlatform.LINUX) {
                cmd = Arrays.asList("pkill", "-x", "steam");
            } else {
                return;
            }
            try {
                runAndCapture(cmd);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("Interrupted while force-closing Steam.", e);
            }
        }

        @Override
        public void start(Path steamDir, SteamPlatform platform) throws IOException {
            List<String> cmd = platform == SteamPlatform.WINDOWS
                    ? buildSteamCommand(steamDir, platform, "-silent")
                    : buildSteamCommand(steamDir, platform, null);
            startDetached(cmd, platform);
        }

        private boolean isWindowsSteamRunning() {
            try {
                CommandResult res = runAndCapture(Arrays.asList(
                        "tasklist", "/FI", "IMAGENAME eq steam.exe", "/NH"));
                return res.exitCode == 0 && res.output.toLowerCase(Locale.ROOT).contains("steam.exe");
            } catch (IOException | InterruptedException e) {
                return false;
            }
        }

        /**
         * Uses {@code pgrep -x steam} (accurate for live processes including Flatpak, never fooled by stale
         * {@code steam.pid} files after a crash), falling back to {@code steam.pid} + {@code /proc/<pid>}
         * only if {@code pgrep} is unavailable.
         */
        private boolean isLinuxSteamRunning(Path steamDir) {
            try {
                CommandResult res = runAndCapture(Arrays.asList("pgrep", "-x", "steam"));
                return res.exitCode == 0;
            } catch (IOException | InterruptedException e) {
                return isPidFileAlive(steamDir);
            }
        }

        private boolean isPidFileAlive(Path steamDir) {
            if (steamDir == null) {
                return false;
            }
            Path pidFile = steamDir.resolve("steam.pid");
            if (!Files.isRegularFile(pidFile)) {
                return false;
            }
            try {
                String pid = new String(Files.readAllBytes(pidFile), StandardCharsets.UTF_8).trim();
                return !pid.isEmpty() && Files.isDirectory(new File("/proc", pid).toPath());
            } catch (IOException ignored) {
                return false;
            }
        }

        private List<String> buildSteamCommand(Path steamDir, SteamPlatform platform, String arg) {
            if (platform == SteamPlatform.WINDOWS) {
                String exe = steamDir.resolve("steam.exe").toString();
                return arg == null ? Arrays.asList(exe) : Arrays.asList(exe, arg);
            }
            if (SteamDiscovery.isFlatpakSteam(steamDir)) {
                return arg == null
                        ? Arrays.asList("flatpak", "run", "com.valvesoftware.Steam")
                        : Arrays.asList("flatpak", "run", "com.valvesoftware.Steam", arg);
            }
            Path steamSh = steamDir.resolve("steam.sh");
            String bin = Files.isExecutable(steamSh) ? steamSh.toString() : "steam";
            return arg == null ? Arrays.asList(bin) : Arrays.asList(bin, arg);
        }

        private void startDetached(List<String> command, SteamPlatform platform) throws IOException {
            File devNull = new File(platform == SteamPlatform.WINDOWS ? "NUL" : "/dev/null");
            new ProcessBuilder(command)
                    .redirectInput(devNull)
                    .redirectOutput(devNull)
                    .redirectError(devNull)
                    .start();
        }

        private CommandResult runAndCapture(List<String> command) throws IOException, InterruptedException {
            Process proc = new ProcessBuilder(command).redirectErrorStream(true).start();
            byte[] out = readStream(proc.getInputStream());
            if (!proc.waitFor(QUERY_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                proc.destroyForcibly();
                return new CommandResult(-1, "");
            }
            return new CommandResult(proc.exitValue(), new String(out, StandardCharsets.UTF_8));
        }

        private static byte[] readStream(InputStream in) throws IOException {
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            byte[] chunk = new byte[1024];
            int n;
            while ((n = in.read(chunk)) != -1) {
                buf.write(chunk, 0, n);
            }
            return buf.toByteArray();
        }

        private static final class CommandResult {
            final int exitCode;
            final String output;

            CommandResult(int exitCode, String output) {
                this.exitCode = exitCode;
                this.output = output;
            }
        }
    }
}
