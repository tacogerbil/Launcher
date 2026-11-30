package com.skcraft.launcher.launch.runtime.download;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.skcraft.launcher.util.Environment;
import com.skcraft.launcher.util.Platform;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Pure logic for Mojang's java-runtime index (all.json): parsing, picking the platform key and
 * finding the manifest reference for a component. No I/O.
 */
public final class MojangJavaIndex {

    /** URL of Mojang's runtime index. */
    public static final String INDEX_URL =
            "https://launchermeta.mojang.com/v1/products/java-runtime/2ec0cc96c44e5a76b9c8b7c39df7210883d12871/all.json";

    private final Map<String, Map<String, List<Entry>>> platforms;

    private MojangJavaIndex(Map<String, Map<String, List<Entry>>> platforms) {
        this.platforms = platforms;
    }

    /** One available build of a component. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Entry {
        public ManifestRef manifest;
        public Version version;
    }

    /** Version label of a build, e.g. {@code 17.0.15}. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Version {
        public String name;
    }

    /** Pointer to a component's file manifest. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ManifestRef {
        public String url;
        public String sha1;
        public long size;
    }

    /**
     * Parse the index JSON.
     *
     * @param json raw index bytes
     * @return the parsed index
     * @throws IOException if the JSON is malformed
     */
    public static MojangJavaIndex parse(byte[] json) throws IOException {
        Map<String, Map<String, List<Entry>>> parsed = new ObjectMapper().readValue(json,
                new TypeReference<Map<String, Map<String, List<Entry>>>>() {});
        if (parsed == null || parsed.isEmpty()) {
            throw new IOException("Java runtime index is empty");
        }
        return new MojangJavaIndex(parsed);
    }

    /**
     * Choose the index platform key for an environment.
     *
     * @param env the environment (platform and os.arch)
     * @return the key, or empty if Mojang has no runtimes for this platform
     */
    public static Optional<String> platformKey(Environment env) {
        String arch = env.getArch() == null ? "" : env.getArch().toLowerCase();
        boolean arm = arch.contains("aarch64") || arch.contains("arm64");
        boolean x64 = arch.equals("amd64") || arch.equals("x86_64") || arch.equals("x64");
        boolean x86 = arch.equals("x86") || arch.equals("i386") || arch.equals("i686");

        if (env.getPlatform() == Platform.WINDOWS) {
            return Optional.ofNullable(arm ? "windows-arm64" : x64 ? "windows-x64" : x86 ? "windows-x86" : null);
        } else if (env.getPlatform() == Platform.MAC_OS_X) {
            return Optional.ofNullable(arm ? "mac-os-arm64" : x64 ? "mac-os" : null);
        } else if (env.getPlatform() == Platform.LINUX) {
            return Optional.ofNullable(x64 ? "linux" : x86 ? "linux-i386" : null);
        }
        return Optional.empty();
    }

    /**
     * Find the manifest for a component on a platform.
     *
     * @param platformKey key from {@link #platformKey(Environment)}
     * @param component component name such as {@code java-runtime-gamma}
     * @return the manifest reference, or empty if that platform has no build of the component
     */
    public Optional<ManifestRef> findManifest(String platformKey, String component) {
        List<Entry> entries = platforms.getOrDefault(platformKey, Collections.<String, List<Entry>>emptyMap())
                .get(component);
        if (entries == null || entries.isEmpty() || entries.get(0).manifest == null
                || entries.get(0).manifest.url == null) {
            return Optional.empty();
        }
        return Optional.of(entries.get(0).manifest);
    }

    /**
     * Get the version label (e.g. {@code 17.0.15}) of a component's build.
     *
     * @param platformKey key from {@link #platformKey(Environment)}
     * @param component component name
     * @return the label, or null if unknown
     */
    public String findVersionName(String platformKey, String component) {
        List<Entry> entries = platforms.getOrDefault(platformKey, Collections.<String, List<Entry>>emptyMap())
                .get(component);
        if (entries == null || entries.isEmpty() || entries.get(0).version == null) {
            return null;
        }
        return entries.get(0).version.name;
    }
}
