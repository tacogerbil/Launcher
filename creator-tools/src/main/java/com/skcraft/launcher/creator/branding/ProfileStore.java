package com.skcraft.launcher.creator.branding;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.skcraft.launcher.creator.model.creator.Workspace;
import org.apache.commons.io.FileUtils;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/** Reads and writes a workspace's {@link BrandingProfile} and its {@code overrides/} folder. */
public class ProfileStore {

    private static final ObjectMapper MAPPER = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

    private final File launcherDir;

    public ProfileStore(File workspaceDir) {
        this.launcherDir = new File(Workspace.getDataDir(workspaceDir), "launcher");
    }

    /** The folder whose files replace same-named launcher resources. */
    public File overridesDir() {
        return new File(launcherDir, "overrides");
    }

    /** Loads the saved profile, or defaults based on the workspace folder name. */
    public BrandingProfile load(String workspaceName) throws IOException {
        File file = new File(launcherDir, "launcher-profile.json");
        return file.isFile() ? MAPPER.readValue(file, BrandingProfile.class)
                : BrandingProfile.defaultsFor(workspaceName);
    }

    /** Saves the profile. */
    public void save(BrandingProfile profile) throws IOException {
        if (!launcherDir.isDirectory() && !launcherDir.mkdirs()) {
            throw new IOException("Cannot create " + launcherDir);
        }
        MAPPER.writeValue(new File(launcherDir, "launcher-profile.json"), profile);
    }

    /** Copies {@code source} into the overrides folder under {@code resourceName}, replacing any older copy. */
    public void setOverride(String resourceName, File source) throws IOException {
        FileUtils.copyFile(source, new File(overridesDir(), resourceName));
    }

    /** Reads every file in the overrides folder, keyed by file name. */
    public Map<String, byte[]> readOverrides() throws IOException {
        Map<String, byte[]> result = new LinkedHashMap<>();
        File[] files = overridesDir().listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isFile()) {
                    result.put(file.getName(), FileUtils.readFileToByteArray(file));
                }
            }
        }
        return result;
    }
}
