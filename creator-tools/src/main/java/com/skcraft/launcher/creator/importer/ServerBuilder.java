package com.skcraft.launcher.creator.importer;

import com.skcraft.concurrency.ProgressObservable;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Builds a server from the modpack itself when there is no official server pack: installs the loader, downloads
 * the server-side mods, copies the overrides. Cancel by interrupting the thread.
 */
public class ServerBuilder implements ProgressObservable {

    private final ImportPlan plan;
    private final File packArchive;
    private final File target;
    private final String java;
    private final boolean acceptEula;
    private final CommandRunner runner;
    private final HttpFetcher http;
    private final SideLookup sides;
    private volatile String status = "Starting...";
    private volatile double progress = -1;

    /**
     * @param plan the resolved plan (downloads filled in)
     * @param packArchive the pack zip/.mrpack for overrides, or null for a bare manifest
     * @param target the server folder; must not exist or be empty
     * @param java Java executable used to run the installer
     * @param acceptEula true to write {@code eula=true}
     * @param runner how external commands are run
     * @param http how files are downloaded
     * @param sides tells which mods are client-only
     */
    public ServerBuilder(ImportPlan plan, File packArchive, File target, String java, boolean acceptEula,
                         CommandRunner runner, HttpFetcher http, SideLookup sides) {
        this.plan = plan;
        this.packArchive = packArchive;
        this.target = target;
        this.java = java;
        this.acceptEula = acceptEula;
        this.runner = runner;
        this.http = http;
        this.sides = sides;
    }

    /**
     * Runs the build. Problems end up in the outcome, not as exceptions.
     *
     * @return what happened
     * @throws InterruptedException if cancelled
     */
    public ServerSetupOutcome run() throws InterruptedException {
        LoaderSpec loader = plan.getLoader();
        if (loader != null && loader.getType() == LoaderSpec.Type.QUILT) {
            return ServerSetupOutcome.skipped(target, "Quilt servers are not supported yet; set the server up by hand.");
        }
        ServerSetupOutcome outcome = new ServerSetupOutcome(target);
        outcome.setFromModpack(true);
        try {
            ServerCommon.checkTarget(target);
            Files.createDirectories(target.toPath());
            outcome.setJavaVersion(ServerCommon.javaVersion(runner, java, target));
            if (loader != null) {
                status = "Installing " + loader + " server (downloads libraries, a few minutes)...";
                progress = 0.05;
                outcome.setLog(new File(target, "installer-run.log"));
                outcome.setInstaller(new ServerLoaderInstaller(http, runner, java).install(loader, target));
            }
            outcome.setSummary(addContent());
            outcome.setEulaWritten(ServerCommon.finish(target, acceptEula));
            progress = 1;
        } catch (ImportException | IOException | RuntimeException e) {
            outcome.setError(String.valueOf(e.getMessage()));
        }
        return outcome;
    }

    private ServerBuildSummary addContent() throws ImportException, IOException, InterruptedException {
        List<String> notes = new ArrayList<>();
        Map<String, String> found = lookUpSides(notes);
        ServerModFilter.Result filtered = ServerModFilter.filter(plan, found);
        List<String> failed = new ArrayList<>();
        int included = downloadMods(filtered.getInclude(), failed);
        int overrides = copyOverrides();
        LoaderSpec loader = plan.getLoader();
        ServerBuildSummary summary = new ServerBuildSummary(loader != null ? loader.toString() : null, included, overrides,
                filtered, failed);
        for (String note : notes) {
            summary.addNote(note);
        }
        return summary;
    }

    private Map<String, String> lookUpSides(List<String> notes) throws InterruptedException {
        status = "Checking which mods are client-only (Modrinth)...";
        progress = 0.2;
        try {
            return sides.serverSides(ServerModFilter.hashesToLookUp(plan));
        } catch (IOException | RuntimeException e) {
            if (Thread.currentThread().isInterrupted()) {
                throw new InterruptedException();
            }
            notes.add("the Modrinth side lookup failed (" + e.getMessage() + "), so every mod was kept; remove client-only mods if the server crashes");
            return Collections.emptyMap();
        }
    }

    private int downloadMods(List<PlannedFile> files, List<String> failed) throws IOException, InterruptedException {
        int done = 0;
        for (int i = 0; i < files.size(); i++) {
            PlannedFile f = files.get(i);
            status = "Downloading " + f.getName() + " (" + (i + 1) + "/" + files.size() + ")...";
            progress = 0.25 + 0.6 * i / Math.max(1, files.size());
            String problem = downloadOne(f);
            if (problem == null) {
                done++;
            } else {
                failed.add(f.getPath() + " (" + problem + ")");
            }
        }
        return done;
    }

    /** @return null on success, else a short reason */
    private String downloadOne(PlannedFile f) throws InterruptedException {
        if (f.getUrl() == null || !f.getUrl().toLowerCase(Locale.ROOT).startsWith("https://")) {
            return "not installed: not https - add by hand";
        }
        if (f.getSha1() == null || f.getSha1().isEmpty()) {
            return "not installed: no checksum - add by hand";
        }
        File dest = null;
        try {
            dest = PackPaths.resolveInside(target, f.getPath());
            http.download(f.getUrl(), dest);
            if (!f.getSha1().equalsIgnoreCase(FileHashes.sha1(dest))) {
                dest.delete();
                return "download failed its SHA-1 check";
            }
            return null;
        } catch (IOException | RuntimeException e) {
            if (dest != null) {
                dest.delete();
            }
            return "download failed: " + e.getMessage();
        }
    }

    private int copyOverrides() throws ImportException, IOException, InterruptedException {
        if (packArchive == null) {
            return 0;
        }
        status = "Copying the pack's overrides...";
        progress = 0.9;
        int count = 0;
        for (String dir : ServerOverrides.dirsFor(plan)) {
            count += SafeUnzip.extract(packArchive, target, name -> ServerOverrides.map(name, dir), p -> { });
        }
        return count;
    }

    @Override
    public double getProgress() {
        return progress;
    }

    @Override
    public String getStatus() {
        return status;
    }
}
