package com.skcraft.launcher.creator.branding.packages;

import com.skcraft.launcher.creator.branding.BrandingException;
import com.skcraft.launcher.launch.runtime.JavaRuntime;
import com.skcraft.launcher.launch.runtime.download.JavaRuntimeInstaller;
import com.skcraft.launcher.launch.runtime.download.RuntimeManifest;
import com.skcraft.launcher.launch.runtime.download.RuntimeStager;

import java.io.File;
import java.io.IOException;
import java.util.Optional;

/**
 * Keeps downloaded Mojang runtimes for every target platform in {@code <workspace>/.modpacks/launcher/java-cache/},
 * so a package build only downloads Java once.
 */
public class JavaRuntimeCache {

    private final File cacheDir;

    /** @param cacheDir the cache folder (created when needed) */
    public JavaRuntimeCache(File cacheDir) {
        this.cacheDir = cacheDir;
    }

    /**
     * Get the runtime root for a platform, downloading and verifying it unless a complete copy is cached.
     *
     * @param need component and major version
     * @param platform target system
     * @return the runtime root (holds {@code bin/})
     * @throws BrandingException if Mojang has no such runtime or it lacks the Java program
     * @throws IOException on network or disk trouble (hashes are checked by the installer)
     * @throws InterruptedException if cancelled
     */
    public File ensure(JavaNeed need, PackagePlatform platform)
            throws BrandingException, IOException, InterruptedException {
        File installDir = RuntimeManifest.installDir(cacheDir, need.getComponent(), platform.getRuntimeKey());
        File root = RuntimeStager.runtimeRoot(installDir);
        if (!isComplete(root, platform)) {
            File temp = new File(cacheDir, "tmp");
            temp.mkdirs();
            Optional<JavaRuntime> installed = new JavaRuntimeInstaller(cacheDir, temp).install(
                    need.getComponent(), need.getMajorVersion(), platform.targetEnvironment());
            if (!installed.isPresent()) {
                throw new BrandingException("Mojang has no " + need.getComponent() + " Java for "
                        + platform.getLabel());
            }
            if (!isComplete(root, platform)) {
                throw new BrandingException("The downloaded " + platform.getLabel() + " Java is missing "
                        + platform.getJavaBinary());
            }
        }
        return root;
    }

    private static boolean isComplete(File root, PackagePlatform platform) {
        return new File(root, platform.getJavaBinary()).isFile() && new File(root, "release").isFile();
    }
}
