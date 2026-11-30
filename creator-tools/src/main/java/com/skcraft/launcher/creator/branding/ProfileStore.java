package com.skcraft.launcher.creator.branding;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.skcraft.launcher.creator.model.creator.Workspace;
import lombok.extern.java.Log;
import org.apache.commons.io.FileUtils;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

/** Reads and writes a workspace's {@link BrandingProfile} and its {@code overrides/} folder. */
@Log
public class ProfileStore {

    private static final String PROFILE_NAME = "launcher-profile.json";
    private static final String BROKEN_PREFIX = PROFILE_NAME + ".broken-";
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    private static final ObjectMapper MAPPER = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

    private final File launcherDir;

    public ProfileStore(File workspaceDir) {
        this.launcherDir = new File(Workspace.getDataDir(workspaceDir), "launcher");
    }

    /** The folder whose files replace same-named launcher resources. */
    public File overridesDir() {
        return new File(launcherDir, "overrides");
    }

    /**
     * Loads the saved profile, or defaults based on the workspace folder name. An empty or unparseable profile file is
     * moved aside to a dated {@code .broken-} copy and defaults are returned instead.
     */
    public BrandingProfile load(String workspaceName) throws IOException {
        File file = profileFile();
        if (!file.isFile()) {
            return BrandingProfile.defaultsFor(workspaceName);
        }
        BrandingProfile profile = readOrNull(file);
        if (profile != null) {
            return profile;
        }
        setAside(file);
        return BrandingProfile.defaultsFor(workspaceName);
    }

    /** Saves the profile atomically, so a failed write never leaves a truncated file. */
    public void save(BrandingProfile profile) throws IOException {
        SafeWrite.replace(profileFile(), temp -> MAPPER.writeValue(temp, profile));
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

    private File profileFile() {
        return new File(launcherDir, PROFILE_NAME);
    }

    /** Returns the parsed profile, or null if the file is empty, not JSON, or not a profile. */
    private static BrandingProfile readOrNull(File file) throws IOException {
        try {
            return MAPPER.readValue(file, BrandingProfile.class);
        } catch (JsonProcessingException e) {
            return null;
        }
    }

    /** Moves a broken profile to a dated copy so nothing is lost, and logs a warning. */
    private void setAside(File file) throws IOException {
        File broken = new File(launcherDir, BROKEN_PREFIX + LocalDateTime.now().format(STAMP));
        Files.move(file.toPath(), broken.toPath());
        log.warning("Launcher profile was empty or unreadable; kept it as " + broken + " and using defaults");
    }
}
