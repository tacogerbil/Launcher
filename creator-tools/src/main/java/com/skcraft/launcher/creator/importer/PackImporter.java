package com.skcraft.launcher.creator.importer;

import com.skcraft.concurrency.ProgressObservable;
import com.skcraft.launcher.builder.BuilderConfig;
import lombok.Value;

import java.io.File;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

/**
 * Runs a whole import: resolve remote files, write the pack folder. Meant to run off the Swing thread.
 */
public class PackImporter implements Callable<PackImporter.Result>, ProgressObservable {

    /** Outcome of an import. */
    @Value
    public static class Result {
        File packDir;
        String report;
        ImportPlan plan;
    }

    private final File input;
    private final ImportPlan plan;
    private final File workspaceDir;
    private final CurseForgeApi api;
    private final Consumer<BuilderConfig> defaults;
    private final boolean downloadServerPack;
    private final ServerSetupRequest setupRequest;
    private final CommandRunner runner;
    private volatile ServerPackDownloader downloader;
    private volatile ProgressObservable setup;
    private volatile String status = "Starting...";
    private volatile double progress = -1;

    /**
     * @param input the pack archive or manifest
     * @param plan the parsed manifest of {@code input}
     * @param workspaceDir the workspace folder the pack folder is created in
     * @param api CurseForge API (may be null for Modrinth packs)
     * @param defaults applies the pack manager's default config values to the new config
     */
    public PackImporter(File input, ImportPlan plan, File workspaceDir, CurseForgeApi api, Consumer<BuilderConfig> defaults) {
        this(input, plan, workspaceDir, api, defaults, false);
    }

    /**
     * Like the short constructor; for CurseForge zips it also looks up the official server pack.
     *
     * @param downloadServerPack true to also download the server pack into {@code <workspace>/serverpacks}
     */
    public PackImporter(File input, ImportPlan plan, File workspaceDir, CurseForgeApi api, Consumer<BuilderConfig> defaults,
                        boolean downloadServerPack) {
        this(input, plan, workspaceDir, api, defaults, downloadServerPack, null, new ProcessCommandRunner());
    }

    /**
     * Like the long constructor, and when {@code setupRequest} is set also installs the downloaded server pack.
     *
     * @param setupRequest where to set the server up, or null to skip. Uses the downloaded official server pack if
     *                     there is one, otherwise (or when forced) builds the server from the modpack
     * @param runner runs the loader installer
     */
    public PackImporter(File input, ImportPlan plan, File workspaceDir, CurseForgeApi api, Consumer<BuilderConfig> defaults,
                        boolean downloadServerPack, ServerSetupRequest setupRequest, CommandRunner runner) {
        this.downloadServerPack = downloadServerPack && !(setupRequest != null && setupRequest.isForceBuildFromPack());
        this.setupRequest = setupRequest;
        this.runner = runner;
        this.input = input;
        this.plan = plan;
        this.workspaceDir = workspaceDir;
        this.api = api;
        this.defaults = defaults;
    }

    @Override
    public Result call() throws Exception {
        File packDir = new File(workspaceDir, plan.getSlug());
        if (new File(packDir, "modpack.json").exists()) {
            throw new ImportException("A modpack already exists in " + packDir + ". Remove it or rename it first.");
        }
        PackWriter writer = new PackWriter(packDir);

        if (!plan.getCurseRefs().isEmpty()) {
            if (api == null) {
                throw new ImportException("A CurseForge API key is required for this pack.");
            }
            step("Resolving " + plan.getCurseRefs().size() + " CurseForge files...", 0.1);
            new CurseForgeResolver(api, hashes -> {
                try {
                    return new ModrinthLookup().lookup(hashes);
                } catch (java.io.IOException e) {
                    throw new java.io.UncheckedIOException(e);
                }
            }).resolve(plan);
        }

        step("Creating pack folder...", 0.3);
        BuilderConfig config = new BuilderConfig();
        defaults.accept(config);
        config.setName(plan.getSlug());
        config.setTitle(plan.getTitle());
        config.setGameVersion(plan.getMinecraftVersion());
        writer.getSrcDir().mkdirs();

        if (plan.getLoader() != null) {
            step("Downloading " + plan.getLoader() + " loader...", 0.4);
            new File(packDir, "loaders").mkdirs();
            writer.downloadLoader(plan.getLoader());
        }

        step("Extracting overrides...", 0.6);
        int overrides;
        boolean archive;
        try (PackSource source = PackSource.open(input)) {
            overrides = source.extractOverrides(plan.getOverrideDirs(), writer.getSrcDir());
            archive = source.isArchive();
        }
        ServerPackOutcome serverPack = serverPack(archive);
        ServerSetupOutcome serverSetup = serverSetup(serverPack, archive);

        step("Writing download list...", 0.9);
        for (PlannedFile file : plan.getDownloads()) {
            writer.writeUrlFile(file);
        }
        String report = ImportReport.build(plan, overrides, serverPack, serverSetup);
        writer.writeReport(report + ImportReport.fileList(plan));
        writer.writeConfig(config);
        step("Done", 1);
        return new Result(packDir, report, plan);
    }

    /** Never fails the import; only cancellation propagates. */
    private ServerPackOutcome serverPack(boolean archive) throws InterruptedException {
        if (api == null || !archive || plan.getFormat() != PackFormat.CURSEFORGE) {
            return ServerPackOutcome.notChecked();
        }
        step("Looking for the official server pack...", 0.8);
        ServerPackOutcome outcome = ServerPackOutcome.fromLookup(new ServerPackFinder(api).find(plan, input));
        ServerPackInfo info = outcome.getInfo();
        if (!downloadServerPack || info == null || info.getDownloadUrl() == null) {
            return outcome;
        }
        downloader = new ServerPackDownloader(info, new File(workspaceDir, "serverpacks"));
        status = "Downloading the server pack...";
        try {
            return outcome.downloaded(downloader.download());
        } catch (java.io.IOException | RuntimeException e) {
            return outcome.downloadFailed(String.valueOf(e.getMessage()));
        } finally {
            downloader = null;
        }
    }

    /** Never fails the import; a failure is reported in the SERVER SETUP section. Only cancellation propagates. */
    private ServerSetupOutcome serverSetup(ServerPackOutcome pack, boolean archive) throws InterruptedException {
        if (setupRequest == null) {
            return null;
        }
        File zip = pack.getDownloadedFile();
        File dir = setupRequest.getTargetDir();
        String java = JavaLocator.find();
        step("Setting up the server...", 0.85);
        if (zip != null) {
            ServerSetup official = new ServerSetup(zip, dir, java, setupRequest.isAcceptEula(), runner);
            return runSetup(official, official::run);
        }
        ServerBuilder builder = new ServerBuilder(plan, archive ? input : null, dir, java, setupRequest.isAcceptEula(),
                runner, HttpFetcher.DEFAULT, new ModrinthLookup());
        return runSetup(builder, builder::run);
    }

    private ServerSetupOutcome runSetup(ProgressObservable observable, InterruptibleSetup job) throws InterruptedException {
        setup = observable;
        try {
            return job.run();
        } finally {
            setup = null;
        }
    }

    /** A server setup job that can be cancelled. */
    private interface InterruptibleSetup {
        ServerSetupOutcome run() throws InterruptedException;
    }

    private void step(String message, double fraction) {
        status = message;
        progress = fraction;
    }

    @Override
    public double getProgress() {
        ServerPackDownloader d = downloader;
        ProgressObservable s = setup;
        double dp = d != null ? d.getProgress() : s != null ? s.getProgress() : -1;
        return dp >= 0 ? 0.8 + 0.2 * dp : progress;
    }

    @Override
    public String getStatus() {
        ProgressObservable s = setup;
        return s != null ? s.getStatus() : status;
    }
}
