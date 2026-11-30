package com.skcraft.launcher.creator.branding.packages;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.skcraft.launcher.builder.BuilderOptions;
import com.skcraft.launcher.creator.model.creator.Workspace;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Reads the Minecraft versions of a workspace's packs straight from its files (read-only). */
public final class WorkspaceVersions {

    private WorkspaceVersions() {
    }

    /**
     * List the distinct Minecraft versions of all packs in the workspace.
     *
     * @param workspaceDir the workspace folder
     * @return versions in pack order; empty if there are no packs or none has a version
     * @throws IOException if workspace.json or a pack's modpack.json is unreadable
     */
    public static List<String> gameVersions(File workspaceDir) throws IOException {
        File file = Workspace.getWorkspaceFile(workspaceDir);
        Set<String> versions = new LinkedHashSet<>();
        if (!file.isFile()) {
            return new ArrayList<>(versions);
        }
        ObjectMapper mapper = new ObjectMapper();
        for (JsonNode pack : mapper.readTree(file).path("packs")) {
            File dir = new File(pack.path("location").asText(""));
            File packDir = dir.isAbsolute() ? dir : new File(workspaceDir, dir.getPath());
            File config = new File(packDir, BuilderOptions.DEFAULT_CONFIG_FILENAME);
            String version = config.isFile() ? mapper.readTree(config).path("gameVersion").asText("") : "";
            if (!version.isEmpty()) {
                versions.add(version);
            }
        }
        return new ArrayList<>(versions);
    }
}
