package com.skcraft.launcher.creator.importer;

import com.skcraft.concurrency.ProgressObservable;
import com.skcraft.launcher.util.HttpRequest;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/**
 * Downloads a server pack to {@code <dir>/<fileName>.part}, checks its SHA-1, then renames it. Cancel by
 * interrupting the running thread.
 */
public class ServerPackDownloader implements ProgressObservable {

    private final ServerPackInfo info;
    private final File dir;
    private volatile HttpRequest current;
    private volatile String status = "Starting...";

    /**
     * @param info the server pack to fetch (must have a download URL)
     * @param dir the folder to put it in, created if missing
     */
    public ServerPackDownloader(ServerPackInfo info, File dir) {
        this.info = info;
        this.dir = dir;
    }

    /**
     * Downloads the file unless an identical one is already there.
     *
     * @return the final file
     * @throws IOException if the download or verification fails
     * @throws InterruptedException if cancelled
     */
    public File download() throws IOException, InterruptedException {
        String name = new File(info.getFileName()).getName();
        if (name.isEmpty() || info.getDownloadUrl() == null) {
            throw new IOException("Server pack has no usable file name or download URL.");
        }
        File target = new File(dir, name);
        if (target.isFile() && matches(target)) {
            status = "Server pack already downloaded";
            return target;
        }
        if (!dir.isDirectory() && !dir.mkdirs()) {
            throw new IOException("Cannot create " + dir);
        }
        File part = new File(dir, name + ".part");
        status = "Downloading " + name + "...";
        try (HttpRequest request = HttpRequest.get(HttpRequest.url(info.getDownloadUrl()))) {
            current = request;
            request.execute().expectResponseCode(200).saveContent(part);
        } finally {
            current = null;
        }
        if (!matches(part)) {
            part.delete();
            throw new IOException("Downloaded server pack failed verification (size or SHA-1 mismatch).");
        }
        Files.move(part.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
        return target;
    }

    private boolean matches(File file) throws IOException {
        if (info.getLength() > 0 && file.length() != info.getLength()) {
            return false;
        }
        return info.getSha1() == null || info.getSha1().equals(FileHashes.sha1(file));
    }

    @Override
    public double getProgress() {
        HttpRequest r = current;
        return r != null ? r.getProgress() : -1;
    }

    @Override
    public String getStatus() {
        return status;
    }
}
