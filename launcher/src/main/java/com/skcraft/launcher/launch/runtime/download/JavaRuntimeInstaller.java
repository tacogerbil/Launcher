package com.skcraft.launcher.launch.runtime.download;

import com.google.common.hash.Hashing;
import com.skcraft.concurrency.DefaultProgress;
import com.skcraft.concurrency.ProgressObservable;
import com.skcraft.launcher.install.HttpDownloader;
import com.skcraft.launcher.launch.runtime.JavaRuntime;
import com.skcraft.launcher.launch.runtime.JavaRuntimeFinder;
import com.skcraft.launcher.util.Environment;
import com.skcraft.launcher.util.HttpRequest;
import com.skcraft.launcher.util.SharedLocale;
import lombok.extern.java.Log;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Downloads a Mojang Java runtime into {@code <baseDir>/runtime/<component>/<platform>/<component>}.
 * Everything is staged under the temp dir and moved into place only when complete and verified.
 */
@Log
public class JavaRuntimeInstaller implements ProgressObservable {

    private final File baseDir;
    private final File tempDir;
    private volatile ProgressObservable progress = new DefaultProgress(0, "");

    /**
     * @param baseDir launcher base directory (runtimes go under {@code runtime/})
     * @param tempDir scratch directory on the same filesystem as baseDir
     */
    public JavaRuntimeInstaller(File baseDir, File tempDir) {
        this.baseDir = baseDir;
        this.tempDir = tempDir;
    }

    /**
     * Download and install a runtime component, unless the platform has none.
     *
     * @param component component name from the version manifest, e.g. {@code java-runtime-gamma}
     * @param majorVersion Java major version, used for the progress text
     * @param env the current environment
     * @return the installed runtime, or empty if Mojang has no build for this platform
     * @throws IOException on network or disk failure, or a bad hash
     * @throws InterruptedException if cancelled
     */
    public Optional<JavaRuntime> install(String component, int majorVersion, Environment env)
            throws IOException, InterruptedException {
        String status = SharedLocale.tr("runner.downloadingJava", majorVersion);
        progress = new DefaultProgress(-1, status);

        Optional<String> platformKey = MojangJavaIndex.platformKey(env);
        if (!platformKey.isPresent()) {
            return Optional.empty();
        }
        MojangJavaIndex index = MojangJavaIndex.parse(fetch(MojangJavaIndex.INDEX_URL, null));
        Optional<MojangJavaIndex.ManifestRef> ref = index.findManifest(platformKey.get(), component);
        if (!ref.isPresent()) {
            return Optional.empty();
        }
        RuntimeManifest manifest = RuntimeManifest.parse(fetch(ref.get().url, ref.get().sha1));

        File work = new File(tempDir, "java-runtime-" + System.currentTimeMillis());
        try {
            File staged = new File(work, "install");
            downloadAndStage(manifest, work, staged, status);
            RuntimeStager.writeReleaseIfMissing(staged, index.findVersionName(platformKey.get(), component));
            File finalDir = RuntimeManifest.installDir(baseDir, component, platformKey.get());
            moveIntoPlace(staged, finalDir);
            return Optional.ofNullable(JavaRuntimeFinder.getRuntimeFromPath(RuntimeStager.runtimeRoot(finalDir)));
        } finally {
            deleteQuietly(work);
        }
    }

    private void downloadAndStage(RuntimeManifest manifest, File work, File staged, final String status)
            throws IOException, InterruptedException {
        final HttpDownloader downloader = new HttpDownloader(new File(work, "dl"));
        Map<String, File> blobs = new HashMap<String, File>();
        for (Map.Entry<String, RuntimeManifest.FileEntry> e : manifest.files.entrySet()) {
            RuntimeManifest.Download raw = e.getValue().raw();
            if ("file".equals(e.getValue().type) && !blobs.containsKey(raw.sha1)) {
                blobs.put(raw.sha1, downloader.download(new URL(raw.url), raw.sha1, raw.size, e.getKey()));
            }
        }
        progress = new ProgressObservable() {
            @Override public double getProgress() { return downloader.getProgress(); }
            @Override public String getStatus() { return status + "\n" + downloader.getStatus(); }
        };
        downloader.execute();
        progress = new DefaultProgress(1, SharedLocale.tr("runner.installingJava"));
        RuntimeStager.stage(manifest, blobs, staged);
    }

    private void moveIntoPlace(File staged, File finalDir) throws IOException {
        File parent = finalDir.getParentFile();
        parent.mkdirs();
        if (finalDir.exists()) {
            deleteQuietly(finalDir);
        }
        java.nio.file.Files.move(staged.toPath(), finalDir.toPath(), StandardCopyOption.ATOMIC_MOVE);
    }

    private byte[] fetch(String url, String sha1) throws IOException, InterruptedException {
        byte[] data = HttpRequest.get(new URL(url)).execute().expectResponseCode(200)
                .returnContent().asBytes();
        if (sha1 != null && !Hashing.sha1().hashBytes(data).toString().equalsIgnoreCase(sha1)) {
            throw new IOException("SHA-1 mismatch downloading " + url);
        }
        return data;
    }

    private static void deleteQuietly(File dir) {
        try {
            java.nio.file.Files.walkFileTree(dir.toPath(), new java.nio.file.SimpleFileVisitor<java.nio.file.Path>() {
                @Override public java.nio.file.FileVisitResult visitFile(java.nio.file.Path f,
                        java.nio.file.attribute.BasicFileAttributes a) throws IOException {
                    java.nio.file.Files.delete(f);
                    return java.nio.file.FileVisitResult.CONTINUE;
                }
                @Override public java.nio.file.FileVisitResult postVisitDirectory(java.nio.file.Path d,
                        IOException e) throws IOException {
                    java.nio.file.Files.delete(d);
                    return java.nio.file.FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException | RuntimeException e) {
            log.warning("Could not clean up " + dir + ": " + e);
        }
    }

    @Override
    public double getProgress() {
        return progress.getProgress();
    }

    @Override
    public String getStatus() {
        return progress.getStatus();
    }
}
