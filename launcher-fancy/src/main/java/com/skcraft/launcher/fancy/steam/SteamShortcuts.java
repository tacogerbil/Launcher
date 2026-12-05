package com.skcraft.launcher.fancy.steam;

import com.skcraft.launcher.fancy.steam.BinaryVdf.VdfEntry;
import com.skcraft.launcher.fancy.steam.BinaryVdf.VdfMap;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.CRC32;

/**
 * Pure operations on a parsed {@code shortcuts.vdf} structure: appid calculation, matching our shortcut,
 * upserting our shortcut, and removing only our shortcut while preserving every other entry intact.
 */
public final class SteamShortcuts {

    private SteamShortcuts() {
    }

    /**
     * Computes Steam's non-Steam shortcut appid: {@code crc32(exe + appName) | 0x80000000},
     * returned as a signed 32-bit integer for the binary VDF {@code appid} field.
     */
    public static int computeAppId(String quotedExe, String appName) {
        String key = (quotedExe == null ? "" : quotedExe) + (appName == null ? "" : appName);
        CRC32 crc = new CRC32();
        crc.update(key.getBytes(StandardCharsets.UTF_8));
        return (int) (crc.getValue() | 0x80000000L);
    }

    /** Formats a signed 32-bit appid as the unsigned decimal string used in Steam grid art filenames. */
    public static String unsignedAppId(int appId) {
        return Integer.toUnsignedString(appId);
    }

    /** Wraps a path in double quotes unless already quoted. */
    public static String quotePath(String path) {
        String trimmed = path == null ? "" : path.trim();
        if (trimmed.length() >= 2 && trimmed.startsWith("\"") && trimmed.endsWith("\"")) {
            return trimmed;
        }
        return "\"" + trimmed + "\"";
    }

    /** Removes surrounding double quotes from a path if present. */
    public static String unquotePath(String path) {
        if (path == null) {
            return "";
        }
        String trimmed = path.trim();
        if (trimmed.length() >= 2 && trimmed.startsWith("\"") && trimmed.endsWith("\"")) {
            return trimmed.substring(1, trimmed.length() - 1);
        }
        return trimmed;
    }

    /** Compares two executable paths (unquoting both; case-insensitive and slash-normalized on Windows). */
    public static boolean sameExe(String a, String b, boolean windows) {
        String cleanA = normalizePath(unquotePath(a), windows);
        String cleanB = normalizePath(unquotePath(b), windows);
        return windows ? cleanA.equalsIgnoreCase(cleanB) : cleanA.equals(cleanB);
    }

    /** Returns true if a shortcut matching {@code exePath} exists in {@code root}. */
    public static boolean hasShortcut(VdfMap root, String exePath, boolean windows) {
        return findShortcut(root, exePath, windows) != null;
    }

    /** Finds the first shortcut entry matching {@code exePath}, or null if absent. */
    public static VdfMap findShortcut(VdfMap root, String exePath, boolean windows) {
        if (root == null) {
            return null;
        }
        VdfMap shortcuts = root.getMapIgnoreCase("shortcuts");
        if (shortcuts == null) {
            return null;
        }
        for (VdfEntry entry : shortcuts.entries()) {
            if (entry.getType() == BinaryVdf.TYPE_MAP) {
                String exe = entry.asMap().getStringIgnoreCase("Exe");
                if (exe != null && sameExe(exe, exePath, windows)) {
                    return entry.asMap();
                }
            }
        }
        return null;
    }

    /**
     * Adds or updates our shortcut in {@code root} (creating a new root if null).
     * Every other shortcut entry and any unknown fields are preserved untouched.
     */
    public static UpsertResult upsert(VdfMap root, ShortcutSpec spec, boolean windows) {
        VdfMap targetRoot = root != null ? root : new VdfMap();
        VdfMap shortcuts = getOrCreateShortcutsMap(targetRoot);
        String quotedExe = quotePath(spec.exePath);
        String quotedStartDir = quotePath(spec.startDir);
        int appId = computeAppId(quotedExe, spec.appName);

        VdfMap existing = findShortcut(targetRoot, spec.exePath, windows);
        if (existing != null) {
            applyFields(existing, appId, spec.appName, quotedExe, quotedStartDir, spec.iconPath);
            return new UpsertResult(targetRoot, appId, false);
        }

        VdfMap created = createShortcutMap(appId, spec.appName, quotedExe, quotedStartDir, spec.iconPath);
        shortcuts.add(VdfEntry.map(nextIndexKey(shortcuts), created));
        return new UpsertResult(targetRoot, appId, true);
    }

    /**
     * Removes only shortcuts matching {@code exePath} from {@code root} and re-indexes remaining entries
     * starting at {@code "0"}. Preserves every other shortcut entry intact.
     */
    public static RemoveResult remove(VdfMap root, String exePath, boolean windows) {
        VdfMap targetRoot = root != null ? root : new VdfMap();
        VdfMap shortcuts = targetRoot.getMapIgnoreCase("shortcuts");
        if (shortcuts == null) {
            return new RemoveResult(targetRoot, false, null);
        }
        List<VdfEntry> kept = new ArrayList<>();
        Integer removedAppId = null;
        boolean removed = false;
        int index = 0;
        for (VdfEntry entry : shortcuts.entries()) {
            if (entry.getType() == BinaryVdf.TYPE_MAP && matchesExe(entry.asMap(), exePath, windows)) {
                removed = true;
                if (removedAppId == null) {
                    removedAppId = extractAppId(entry.asMap());
                }
            } else {
                kept.add(entry.getType() == BinaryVdf.TYPE_MAP
                        ? entry.withKey(Integer.toString(index++))
                        : entry);
            }
        }
        if (removed) {
            shortcuts.replaceAll(kept);
        }
        return new RemoveResult(targetRoot, removed, removedAppId);
    }

    private static VdfMap getOrCreateShortcutsMap(VdfMap root) {
        VdfMap shortcuts = root.getMapIgnoreCase("shortcuts");
        if (shortcuts == null) {
            shortcuts = new VdfMap();
            root.add(VdfEntry.map("shortcuts", shortcuts));
        }
        return shortcuts;
    }

    private static VdfMap createShortcutMap(int appId, String appName, String quotedExe,
            String quotedStartDir, String iconPath) {
        VdfMap map = new VdfMap();
        map.add(VdfEntry.int32("appid", appId));
        map.add(VdfEntry.string("AppName", appName));
        map.add(VdfEntry.string("Exe", quotedExe));
        map.add(VdfEntry.string("StartDir", quotedStartDir));
        map.add(VdfEntry.string("icon", iconPath));
        map.add(VdfEntry.string("ShortcutPath", ""));
        map.add(VdfEntry.string("LaunchOptions", ""));
        map.add(VdfEntry.int32("IsHidden", 0));
        map.add(VdfEntry.int32("AllowDesktopConfig", 1));
        map.add(VdfEntry.int32("AllowOverlay", 1));
        map.add(VdfEntry.int32("OpenVR", 0));
        map.add(VdfEntry.int32("Devkit", 0));
        map.add(VdfEntry.string("DevkitGameID", ""));
        map.add(VdfEntry.int32("DevkitOverrideAppID", 0));
        map.add(VdfEntry.int32("LastPlayTime", 0));
        map.add(VdfEntry.string("FlatpakAppID", ""));
        map.add(VdfEntry.map("tags", new VdfMap()));
        return map;
    }

    private static void applyFields(VdfMap map, int appId, String appName, String quotedExe,
            String quotedStartDir, String iconPath) {
        map.putOrReplaceIgnoreCase(VdfEntry.int32("appid", appId));
        map.putOrReplaceIgnoreCase(VdfEntry.string("AppName", appName));
        map.putOrReplaceIgnoreCase(VdfEntry.string("Exe", quotedExe));
        map.putOrReplaceIgnoreCase(VdfEntry.string("StartDir", quotedStartDir));
        map.putOrReplaceIgnoreCase(VdfEntry.string("icon", iconPath));
        map.putOrReplaceIgnoreCase(VdfEntry.string("LaunchOptions", ""));
        map.putOrReplaceIgnoreCase(VdfEntry.int32("AllowDesktopConfig", 1));
        map.putOrReplaceIgnoreCase(VdfEntry.int32("AllowOverlay", 1));
    }

    private static String nextIndexKey(VdfMap shortcuts) {
        int max = -1;
        for (VdfEntry entry : shortcuts.entries()) {
            try {
                max = Math.max(max, Integer.parseInt(entry.getKey()));
            } catch (NumberFormatException ignored) {
                // Non-numeric key; ignore when picking the next index.
            }
        }
        return Integer.toString(max + 1);
    }

    private static boolean matchesExe(VdfMap entryMap, String exePath, boolean windows) {
        String exe = entryMap.getStringIgnoreCase("Exe");
        return exe != null && sameExe(exe, exePath, windows);
    }

    private static Integer extractAppId(VdfMap entryMap) {
        Integer stored = entryMap.getIntIgnoreCase("appid");
        if (stored != null) {
            return stored;
        }
        String exe = entryMap.getStringIgnoreCase("Exe");
        String name = entryMap.getStringIgnoreCase("AppName");
        return exe != null ? computeAppId(exe, name == null ? "" : name) : null;
    }

    private static String normalizePath(String path, boolean windows) {
        return windows ? path.replace('/', '\\') : path;
    }

    /** Input fields for our launcher's Steam shortcut. */
    public static final class ShortcutSpec {
        public final String appName;
        public final String exePath;
        public final String startDir;
        public final String iconPath;

        public ShortcutSpec(String appName, String exePath, String startDir, String iconPath) {
            this.appName = appName == null ? "" : appName;
            this.exePath = exePath == null ? "" : exePath;
            this.startDir = startDir == null ? "" : startDir;
            this.iconPath = iconPath == null ? "" : iconPath;
        }
    }

    /** Result of {@link #upsert(VdfMap, ShortcutSpec, boolean)}. */
    public static final class UpsertResult {
        public final VdfMap root;
        public final int appId;
        public final boolean created;

        public UpsertResult(VdfMap root, int appId, boolean created) {
            this.root = root;
            this.appId = appId;
            this.created = created;
        }
    }

    /** Result of {@link #remove(VdfMap, String, boolean)}. */
    public static final class RemoveResult {
        public final VdfMap root;
        public final boolean removed;
        public final Integer removedAppId;

        public RemoveResult(VdfMap root, boolean removed, Integer removedAppId) {
            this.root = root;
            this.removed = removed;
            this.removedAppId = removedAppId;
        }
    }
}
