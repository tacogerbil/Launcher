package com.skcraft.launcher.creator.branding;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;

/**
 * Pure logic: turns a profile into the set of edits to apply to the launcher and bootstrap template jars.
 * No disk or network access; see {@link JarPatcher} for applying the result.
 */
public final class BrandingPlan {

    static final String RES = "com/skcraft/launcher/";
    static final String LAUNCHER_PROPERTIES = RES + "launcher.properties";
    static final String LAUNCHER_LANG = RES + "lang/Launcher.properties";
    static final String BOOTSTRAP_PROPERTIES = RES + "bootstrap.properties";
    static final String BOOTSTRAP_LANG = RES + "lang/Bootstrap.properties";

    private BrandingPlan() {
    }

    /**
     * Checks the profile and returns a cleaned copy: trimmed values, jar name without ".jar".
     *
     * @throws BrandingException with a message for the owner if something is unusable
     */
    public static BrandingProfile validate(BrandingProfile in) throws BrandingException {
        BrandingProfile p = new BrandingProfile();
        p.setDisplayName(require("Display name", in.getDisplayName()));
        if (!p.getDisplayName().matches("[^%{}\\\\\\r\\n]+")) {
            throw new BrandingException("Display name cannot contain % { } \\ or line breaks.");
        }
        p.setShortName(require("Short name", in.getShortName()));
        if (!p.getShortName().matches("[A-Za-z0-9][A-Za-z0-9 _.-]*")) {
            throw new BrandingException("Short name may only use letters, digits, space, _ . and -.");
        }
        p.setOfflinePlayerName(require("Offline player name", in.getOfflinePlayerName()));
        String jar = require("Jar file name", in.getJarName()).replaceAll("(?i)\\.jar$", "");
        if (!jar.matches("[A-Za-z0-9][A-Za-z0-9._-]*")) {
            throw new BrandingException("Jar file name may only use letters, digits, _ . and - (no spaces).");
        }
        p.setJarName(jar);
        p.setStyles(in.getStyles());
        p.setMainStyle(in.getMainStyle());
        if (!p.getStyles().contains(p.getMainStyle())) {
            throw new BrandingException("The main edition must be one of the ticked styles.");
        }
        p.setVersion(in.getVersion() == null ? "" : in.getVersion().trim());
        p.setUploadUrl(in.getUploadUrl() == null ? "" : in.getUploadUrl().trim());
        return p;
    }

    /**
     * Edits for one edition's launcher jar. {@code listingFile} is "packages.php" or "packages.json".
     */
    public static Map<String, UnaryOperator<byte[]>> launcherEdits(BrandingProfile p, Edition edition,
            String uploadUrl, String listingFile, String version, Set<String> entryNames, Map<String, byte[]> overrides) {
        Map<String, UnaryOperator<byte[]>> edits = new LinkedHashMap<>();
        Map<String, String> props = new LinkedHashMap<>();
        props.put("version", version);
        props.put("launcherShortname", p.getShortName());
        props.put("offlinePlayerName", p.getOfflinePlayerName());
        props.put("newsUrl", formatSafe(uploadUrl) + "/news.html?version=%s");
        props.put("newsMarkdownUrl", formatSafe(uploadUrl) + "/news.md?version=%s");
        props.put("packageListUrl", formatSafe(uploadUrl) + "/" + listingFile + "?key=%s");
        props.put("selfUpdateUrl", uploadUrl + "/" + edition.latestFileName());
        edits.put(LAUNCHER_PROPERTIES, propertiesEdit(props));
        Map<String, String> lang = new LinkedHashMap<>();
        String title = messageSafe(p.getDisplayName());
        lang.put("launcher.title", title + " (v{0})");
        lang.put("launcher.appTitle", title);
        lang.put("console.trayTooltip", title);
        lang.put("console.trayTitle", title);
        edits.put(LAUNCHER_LANG, propertiesEdit(lang));
        addOverrides(edits, entryNames, overrides);
        return edits;
    }

    /** Edits for one edition's bootstrap jar. */
    public static Map<String, UnaryOperator<byte[]>> bootstrapEdits(BrandingProfile p, Edition edition, String uploadUrl,
            Set<String> entryNames, Map<String, byte[]> overrides) {
        Map<String, UnaryOperator<byte[]>> edits = new LinkedHashMap<>();
        Map<String, String> props = new LinkedHashMap<>();
        String home = edition.homeName(p.getShortName());
        props.put("homeFolderWindows", home);
        props.put("homeFolderLinux", folderSlug(home));
        props.put("homeFolder", "." + folderSlug(home).replace("_", ""));
        props.put("launcherClass", edition.getStyle().getLauncherClass());
        props.put("latestUrl", uploadUrl + "/" + edition.latestFileName());
        edits.put(BOOTSTRAP_PROPERTIES, propertiesEdit(props));
        final String name = PropertiesPatcher.escapeValue(messageSafe(p.getDisplayName()));
        edits.put(BOOTSTRAP_LANG, old -> bytes(
                latin1(old).replace("SKCraft Launcher", name).replace("The SKCraft launcher", "The " + name)));
        addOverrides(edits, entryNames, overrides);
        return edits;
    }

    /** Lower-case letters, digits and underscores only, for folder names. */
    static String folderSlug(String shortName) {
        String slug = shortName.toLowerCase().replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
        return slug.isEmpty() ? "launcher" : slug;
    }

    /** Doubles % so the launcher's String.format on the news and package URLs leaves the URL as written. */
    static String formatSafe(String url) {
        return url.replace("%", "%%");
    }

    /** Swaps ASCII apostrophes for typographic ones; MessageFormat would otherwise eat them. */
    static String messageSafe(String text) {
        return text.replace('\'', '’');
    }

    private static void addOverrides(Map<String, UnaryOperator<byte[]>> edits, Set<String> entryNames,
            Map<String, byte[]> overrides) {
        Map<String, String> byBaseName = new HashMap<>();
        for (String entry : entryNames) {
            if (entry.startsWith(RES) && entry.indexOf('/', RES.length()) < 0 && entry.length() > RES.length()) {
                byBaseName.put(entry.substring(RES.length()), entry);
            }
        }
        for (Map.Entry<String, byte[]> override : overrides.entrySet()) {
            String target = byBaseName.get(override.getKey());
            if (target != null && !target.endsWith(".properties") && !target.endsWith(".class")) {
                final byte[] data = override.getValue();
                edits.put(target, old -> data);
            }
        }
    }

    private static UnaryOperator<byte[]> propertiesEdit(final Map<String, String> values) {
        return old -> bytes(PropertiesPatcher.setValues(latin1(old), values));
    }

    private static String require(String label, String value) throws BrandingException {
        if (value == null || value.trim().isEmpty()) {
            throw new BrandingException(label + " is required.");
        }
        return value.trim();
    }

    private static String latin1(byte[] data) {
        return new String(data, StandardCharsets.ISO_8859_1);
    }

    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.ISO_8859_1);
    }
}
