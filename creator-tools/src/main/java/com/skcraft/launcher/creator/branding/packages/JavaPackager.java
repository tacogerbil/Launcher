package com.skcraft.launcher.creator.branding.packages;

import com.skcraft.launcher.creator.branding.BrandingException;
import com.skcraft.launcher.creator.branding.BrandingProfile;
import com.skcraft.launcher.creator.branding.Edition;
import com.skcraft.launcher.creator.branding.JarSource;
import com.skcraft.launcher.creator.model.creator.Workspace;
import org.apache.commons.io.IOUtils;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Builds the Java-included packages (Windows zip, Linux / SteamOS tar.gz) for an edition, next to its jars.
 * A failure of one package is logged and never stops the others or loses already-built jars.
 */
public class JavaPackager {

    private final File workspaceDir;
    private final JarSource windowsStub;
    private final MojangJavaLookup lookup = new MojangJavaLookup();
    private final JavaRuntimeCache cache;
    private JavaNeed need;

    /**
     * @param workspaceDir the workspace (its packs decide the Java; the cache lives under {@code .modpacks})
     * @param windowsStub the generic launch4j exe bundled in Creator Tools
     */
    public JavaPackager(File workspaceDir, JarSource windowsStub) {
        this.workspaceDir = workspaceDir;
        this.windowsStub = windowsStub;
        this.cache = new JavaRuntimeCache(new File(new File(Workspace.getDataDir(workspaceDir), "launcher"),
                "java-cache"));
    }

    /**
     * Build the platforms the profile asks for. Problems are added to {@code log}; this does not throw.
     *
     * @param profile the (validated) profile
     * @param edition the edition whose bootstrap jar goes in
     * @param bootstrapJar that edition's branded bootstrap jar
     * @param launchersDir where the jars and packages are written
     * @param now build time (names old-file backups)
     * @param log lines for the build result
     * @param status receives progress text
     */
    public void build(BrandingProfile profile, Edition edition, File bootstrapJar, File launchersDir,
            LocalDateTime now, List<String> log, Consumer<String> status) {
        List<PackagePlatform> platforms = new ArrayList<>();
        if (profile.isJavaPackageWindows()) {
            platforms.add(PackagePlatform.WINDOWS);
        }
        if (profile.isJavaPackageLinux()) {
            platforms.add(PackagePlatform.LINUX);
        }
        for (PackagePlatform platform : platforms) {
            try {
                buildOne(profile, edition, platform, bootstrapJar, launchersDir, now, log, status);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.add("Java package for " + platform.getLabel() + " was cancelled.");
                return;
            } catch (IOException | BrandingException | RuntimeException e) {
                log.add("Java package for " + platform.getLabel() + " FAILED (the launcher jars are fine): "
                        + e.getMessage());
            }
        }
    }

    private void buildOne(BrandingProfile profile, Edition edition, PackagePlatform platform, File bootstrapJar,
            File launchersDir, LocalDateTime now, List<String> log, Consumer<String> status)
            throws IOException, BrandingException, InterruptedException {
        status.accept("Working out which Java " + platform.getLabel() + " needs...");
        JavaNeed java = javaNeed(log);
        status.accept("Getting Java " + java.getMajorVersion() + " for " + platform.getLabel() + "...");
        File runtimeRoot = cache.ensure(java, platform);

        status.accept("Packing " + platform.getLabel() + " package...");
        String folder = PackageLayout.folderName(profile.getDisplayName());
        List<PackageEntry> entries = new ArrayList<>(PackagePlan.fixedEntries(platform, profile.getDisplayName(),
                folder, bootstrapJar, platform == PackagePlatform.WINDOWS ? stubBytes() : null));
        entries.addAll(RuntimeTree.entries(runtimeRoot.toPath(), folder, platform.isTar()));

        File target = new File(launchersDir, platform.archiveName(edition.baseName(profile.getJarName())));
        File temp = new File(launchersDir, target.getName() + ".tmp");
        try {
            if (platform.isTar()) {
                ArchiveWriter.writeTarGz(temp.toPath(), entries);
            } else {
                ArchiveWriter.writeZip(temp.toPath(), entries);
            }
            FileReplacer.replace(temp, target, now, log);
        } finally {
            Files.deleteIfExists(temp.toPath());
        }
        log.add("Wrote " + target + " (" + (target.length() / (1024 * 1024)) + " MB, Java "
                + java.getMajorVersion() + ")");
    }

    private JavaNeed javaNeed(List<String> log) throws BrandingException, IOException, InterruptedException {
        if (need == null) {
            List<String> versions = WorkspaceVersions.gameVersions(workspaceDir);
            need = lookup.need(versions);
            log.add("Java-included packages bundle Java " + need.getMajorVersion() + " (" + need.getComponent()
                    + ", the highest needed by Minecraft " + versions + ")");
        }
        return need;
    }

    private byte[] stubBytes() throws IOException {
        try (InputStream in = windowsStub.open()) {
            return IOUtils.toByteArray(in);
        }
    }
}
