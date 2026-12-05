package com.skcraft.launcher.fancy.steam;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pure discovery logic for Steam installations, userdata folders, portable package layout,
 * and Steam launch environment detection. Performs no disk or process I/O itself.
 */
public final class SteamDiscovery {

    /** Fallback Steam install path on Windows when the registry query yields nothing. */
    public static final String WINDOWS_DEFAULT_STEAM = "C:\\Program Files (x86)\\Steam";

    private static final String PORTABLE_MARKER = "portable.txt";
    private static final String LINUX_START_SCRIPT = "start.sh";
    private static final Pattern REG_LINE = Pattern.compile("(?i)SteamPath\\s+REG_\\w+\\s+(.+)");
    private static final Pattern DIGITS = Pattern.compile("\\d+");

    private SteamDiscovery() {
    }

    /** Supported OS families for Steam integration. macOS maps to {@link SteamPlatform#OTHER}. */
    public enum SteamPlatform {
        WINDOWS,
        LINUX,
        OTHER
    }

    /** Identifies the OS family from {@code os.name}. */
    public static SteamPlatform detectPlatform(String osName) {
        if (osName == null) {
            return SteamPlatform.OTHER;
        }
        String lower = osName.toLowerCase(Locale.ROOT);
        if (lower.contains("win")) {
            return SteamPlatform.WINDOWS;
        }
        if (lower.contains("linux")) {
            return SteamPlatform.LINUX;
        }
        return SteamPlatform.OTHER;
    }

    /**
     * Returns true when the environment indicates the launcher was started by Steam
     * ({@code SteamAppId}, {@code SteamGameId}, or {@code SteamClientLaunch} set and non-empty).
     */
    public static boolean isLaunchedFromSteam(Map<String, String> env) {
        if (env == null || env.isEmpty()) {
            return false;
        }
        for (Map.Entry<String, String> entry : env.entrySet()) {
            String key = entry.getKey();
            if (isSteamEnvKey(key) && isNonEmpty(entry.getValue())) {
                return true;
            }
        }
        return false;
    }

    /** Standard Linux Steam install locations in search order. */
    public static List<Path> linuxSteamCandidates(Path homeDir) {
        if (homeDir == null) {
            return new ArrayList<>();
        }
        return Arrays.asList(
                homeDir.resolve(".steam").resolve("steam"),
                homeDir.resolve(".local").resolve("share").resolve("Steam"),
                homeDir.resolve(".var").resolve("app").resolve("com.valvesoftware.Steam")
                        .resolve(".local").resolve("share").resolve("Steam"));
    }

    /** Windows Steam install candidates: registry path first (if present), then the default Program Files path. */
    public static List<Path> windowsSteamCandidates(String regQueryOutput) {
        List<Path> out = new ArrayList<>();
        String fromReg = parseWindowsRegQuery(regQueryOutput);
        if (fromReg != null) {
            out.add(Paths.get(fromReg));
        }
        out.add(Paths.get(WINDOWS_DEFAULT_STEAM));
        return out;
    }

    /** Extracts the SteamPath value from {@code reg query HKCU\Software\Valve\Steam /v SteamPath} output. */
    public static String parseWindowsRegQuery(String output) {
        if (output == null || output.isEmpty()) {
            return null;
        }
        for (String line : output.split("\\r?\\n")) {
            Matcher m = REG_LINE.matcher(line);
            if (m.find()) {
                String path = m.group(1).trim();
                if (!path.isEmpty()) {
                    return path.replace('/', '\\');
                }
            }
        }
        return null;
    }

    /** Returns true if the given Steam directory belongs to the Linux Flatpak install. */
    public static boolean isFlatpakSteam(Path steamDir) {
        return steamDir != null && steamDir.toString().contains("com.valvesoftware.Steam");
    }

    /**
     * Picks the Steam {@code userdata/<accountId>} directory to modify:
     * <ol>
     * <li>Matches {@code mostRecentAccountId} from {@code loginusers.vdf} if present.</li>
     * <li>Falls back to the sole numeric userdata folder if there is only one.</li>
     * <li>Otherwise picks the newest-modified numeric userdata folder.</li>
     * </ol>
     */
    public static Path selectUserDataDir(List<Path> userDirs, String mostRecentAccountId,
            Function<Path, Long> lastModifiedMs) {
        List<Path> numeric = filterNumericDirs(userDirs);
        if (numeric.isEmpty()) {
            return null;
        }
        if (mostRecentAccountId != null && !mostRecentAccountId.isEmpty()) {
            for (Path dir : numeric) {
                if (mostRecentAccountId.equals(fileName(dir))) {
                    return dir;
                }
            }
        }
        if (numeric.size() == 1) {
            return numeric.get(0);
        }
        return newestDir(numeric, lastModifiedMs);
    }

    /**
     * Verifies whether {@code dir} is a portable launcher package and resolves its launch target
     * ({@code <Folder>.exe} on Windows, {@code start.sh} on Linux). Returns {@code null} otherwise.
     */
    public static PortableTarget findPortableTarget(Path dir, SteamPlatform platform,
            Predicate<Path> isFile, Function<Path, List<Path>> listFiles) {
        if (dir == null || platform == SteamPlatform.OTHER) {
            return null;
        }
        if (!isFile.test(dir.resolve(PORTABLE_MARKER))) {
            return null;
        }
        Path exe = platform == SteamPlatform.LINUX
                ? findLinuxTarget(dir, isFile)
                : findWindowsTarget(dir, isFile, listFiles);
        return exe != null ? new PortableTarget(dir, exe) : null;
    }

    private static Path findLinuxTarget(Path dir, Predicate<Path> isFile) {
        Path script = dir.resolve(LINUX_START_SCRIPT);
        return isFile.test(script) ? script : null;
    }

    private static Path findWindowsTarget(Path dir, Predicate<Path> isFile,
            Function<Path, List<Path>> listFiles) {
        String folder = fileName(dir);
        if (!folder.isEmpty()) {
            Path preferred = dir.resolve(folder + ".exe");
            if (isFile.test(preferred)) {
                return preferred;
            }
        }
        List<Path> entries = listFiles.apply(dir);
        if (entries == null) {
            return null;
        }
        for (Path entry : entries) {
            if (isFile.test(entry) && fileName(entry).toLowerCase(Locale.ROOT).endsWith(".exe")) {
                return entry;
            }
        }
        return null;
    }

    private static List<Path> filterNumericDirs(List<Path> userDirs) {
        List<Path> nonZero = new ArrayList<>();
        List<Path> zero = new ArrayList<>();
        if (userDirs == null) {
            return nonZero;
        }
        for (Path dir : userDirs) {
            String name = fileName(dir);
            if (DIGITS.matcher(name).matches()) {
                if ("0".equals(name)) {
                    zero.add(dir);
                } else {
                    nonZero.add(dir);
                }
            }
        }
        return nonZero.isEmpty() ? zero : nonZero;
    }

    private static Path newestDir(List<Path> dirs, Function<Path, Long> lastModifiedMs) {
        Path best = dirs.get(0);
        long bestTime = lastModifiedMs.apply(best);
        for (int i = 1; i < dirs.size(); i++) {
            Path candidate = dirs.get(i);
            long time = lastModifiedMs.apply(candidate);
            if (time > bestTime) {
                best = candidate;
                bestTime = time;
            }
        }
        return best;
    }

    private static boolean isSteamEnvKey(String key) {
        return "SteamAppId".equalsIgnoreCase(key)
                || "SteamGameId".equalsIgnoreCase(key)
                || "SteamClientLaunch".equalsIgnoreCase(key);
    }

    private static boolean isNonEmpty(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private static String fileName(Path path) {
        Path name = path == null ? null : path.getFileName();
        return name == null ? "" : name.toString();
    }

    /** Verified portable launcher directory and its platform launch executable. */
    public static final class PortableTarget {
        public final Path portableDir;
        public final Path executable;

        public PortableTarget(Path portableDir, Path executable) {
            this.portableDir = portableDir;
            this.executable = executable;
        }
    }
}
