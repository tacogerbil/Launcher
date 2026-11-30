package com.skcraft.launcher.creator.branding.packages;

import com.skcraft.launcher.creator.branding.BrandingException;
import com.skcraft.launcher.model.minecraft.JavaVersion;
import com.skcraft.launcher.model.minecraft.ReleaseList;
import com.skcraft.launcher.model.minecraft.Version;
import com.skcraft.launcher.model.minecraft.VersionManifest;
import com.skcraft.launcher.util.HttpRequest;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static com.skcraft.launcher.util.HttpRequest.url;

/**
 * Finds which Java a Minecraft version needs by reading Mojang's version JSON ({@code javaVersion}).
 * Same endpoint the launcher uses ({@code versionManifestUrl} in launcher.properties).
 */
public class MojangJavaLookup {

    static final String VERSION_MANIFEST_URL = "https://launchermeta.mojang.com/mc/game/version_manifest.json";

    /**
     * Work out the Java for a set of Minecraft versions: the highest major version wins.
     *
     * @param gameVersions Minecraft versions of the workspace's packs
     * @return the Java to bundle
     * @throws BrandingException if there are no versions, a version is unknown, or none names a Java
     * @throws IOException on network trouble
     * @throws InterruptedException if cancelled
     */
    public JavaNeed need(List<String> gameVersions) throws BrandingException, IOException, InterruptedException {
        if (gameVersions.isEmpty()) {
            throw new BrandingException("The workspace has no modpack with a Minecraft version, so the Java to "
                    + "include is unknown. Add a modpack first.");
        }
        ReleaseList releases = HttpRequest.get(url(VERSION_MANIFEST_URL)).execute().expectResponseCode(200)
                .returnContent().asJson(ReleaseList.class);
        List<JavaVersion> found = new ArrayList<>();
        for (String gameVersion : gameVersions) {
            Version version = releases.find(gameVersion);
            if (version == null) {
                throw new BrandingException("Mojang does not list Minecraft " + gameVersion);
            }
            VersionManifest manifest = HttpRequest.get(url(version.getUrl())).execute().expectResponseCode(200)
                    .returnContent().asJson(VersionManifest.class);
            if (manifest.getJavaVersion() == null) {
                throw new BrandingException("Mojang's data for Minecraft " + gameVersion
                        + " does not say which Java it needs.");
            }
            found.add(manifest.getJavaVersion());
        }
        return JavaNeed.highest(found);
    }
}
