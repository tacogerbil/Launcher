package com.skcraft.launcher.creator.importer;

import com.google.common.io.Files;
import com.skcraft.launcher.builder.BuilderConfig;
import com.skcraft.launcher.creator.model.creator.Pack;
import com.skcraft.launcher.persistence.Persistence;
import com.skcraft.launcher.util.HttpRequest;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Disk and network output of an import: modpack.json, loader jar, .url.txt files, report.
 */
public class PackWriter {

    private final File packDir;

    public PackWriter(File packDir) {
        this.packDir = packDir;
    }

    public File getSrcDir() {
        return new File(packDir, "src");
    }

    /**
     * Creates the guide folders and writes modpack.json the same way the pack manager does.
     *
     * @param config the builder config
     * @throws IOException on write failure
     */
    public void writeConfig(BuilderConfig config) throws IOException {
        Pack pack = new Pack();
        pack.setLocation(packDir.getAbsolutePath());
        pack.createGuideFolders();
        Persistence.write(pack.getConfigFile(), config, Persistence.L2F_LIST_PRETTY_PRINTER);
    }

    /**
     * Downloads the loader jar into loaders/ (the builder only reads real jars there).
     *
     * @param loader the loader
     * @throws ImportException if the download fails
     */
    public void downloadLoader(LoaderSpec loader) throws ImportException {
        File target = new File(new File(packDir, "loaders"), loader.getFileName());
        File part = new File(target.getPath() + ".part");
        try (HttpRequest request = HttpRequest.get(HttpRequest.url(loader.getDownloadUrl()))) {
            request.execute().expectResponseCode(200).saveContent(part);
        } catch (IOException e) {
            throw new ImportException("Could not download the " + loader + " loader from "
                    + loader.getDownloadUrl() + ": " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ImportException("Interrupted while downloading the loader", e);
        }
        if (!part.renameTo(target)) {
            throw new ImportException("Could not save the loader jar to " + target);
        }
    }

    /**
     * Writes a {@code <path>.url.txt} file (line 1 URL, line 2 SHA-1) for a remote file.
     *
     * @param file the file
     * @throws IOException on write failure
     */
    public void writeUrlFile(PlannedFile file) throws IOException {
        File target = PackPaths.resolveInside(getSrcDir(), file.getPath() + ".url.txt");
        target.getParentFile().mkdirs();
        String content = file.getUrl() + (file.getSha1() != null ? "\n" + file.getSha1() : "") + "\n";
        Files.write(content, target, StandardCharsets.UTF_8);
    }

    /**
     * Writes IMPORT_REPORT.txt.
     *
     * @param report the text
     * @throws IOException on write failure
     */
    public void writeReport(String report) throws IOException {
        Files.write(report, new File(packDir, "IMPORT_REPORT.txt"), StandardCharsets.UTF_8);
    }
}
