package com.skcraft.launcher.creator.importer;

import com.skcraft.concurrency.ProgressObservable;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Turns a downloaded server pack zip into a ready-to-run server folder: extract, run the Forge/NeoForge
 * installer, copy default server.properties, write eula.txt (only if accepted). Cancel by interrupting the thread.
 */
public class ServerSetup implements ProgressObservable {

    static final long INSTALLER_TIMEOUT_SECONDS = 15 * 60;

    private final File zip;
    private final File target;
    private final String java;
    private final boolean acceptEula;
    private final CommandRunner runner;
    private volatile String status = "Starting...";
    private volatile double progress = -1;

    /**
     * @param zip the server pack zip
     * @param target the server folder; must not exist or be empty
     * @param java Java executable used to run the installer
     * @param acceptEula true to write {@code eula=true}
     * @param runner how external commands are run
     */
    public ServerSetup(File zip, File target, String java, boolean acceptEula, CommandRunner runner) {
        this.zip = zip;
        this.target = target;
        this.java = java;
        this.acceptEula = acceptEula;
        this.runner = runner;
    }

    /**
     * Runs the setup. Problems end up in the outcome, not as exceptions.
     *
     * @return what happened
     * @throws InterruptedException if cancelled
     */
    public ServerSetupOutcome run() throws InterruptedException {
        ServerSetupOutcome outcome = new ServerSetupOutcome(target);
        try {
            ServerCommon.checkTarget(target);
            status = "Extracting the server pack...";
            SafeUnzip.extract(zip, target, p -> progress = p * 0.3);
            outcome.setJavaVersion(ServerCommon.javaVersion(runner, java, target));
            install(outcome);
            outcome.setEulaWritten(ServerCommon.finish(target, acceptEula));
            progress = 1;
        } catch (ImportException | IOException | RuntimeException e) {
            outcome.setError(String.valueOf(e.getMessage()));
        }
        return outcome;
    }

    private void install(ServerSetupOutcome outcome) throws ImportException, IOException, InterruptedException {
        File installer = findInstaller();
        if (installer == null) {
            return;
        }
        outcome.setInstaller(installer.getName());
        File log = new File(target, "installer-run.log");
        outcome.setLog(log);
        status = "Running " + installer.getName() + " (this downloads libraries, a few minutes)...";
        progress = 0.4;
        int code;
        try {
            code = runner.run(Arrays.asList(java, "-jar", installer.getName(), "--installServer"), target, log,
                    INSTALLER_TIMEOUT_SECONDS);
        } catch (IOException e) {
            throw new IOException("Installer did not finish (" + e.getMessage() + "). See " + log);
        }
        if (code != 0) {
            throw new IOException("Installer exited with code " + code + ". See " + log);
        }
    }

    private File findInstaller() throws ImportException {
        List<File> found = new ArrayList<>();
        File[] files = target.listFiles();
        for (File f : files != null ? files : new File[0]) {
            String name = f.getName().toLowerCase();
            if (f.isFile() && name.contains("installer") && name.endsWith(".jar")) {
                found.add(f);
            }
        }
        if (found.size() > 1) {
            throw new ImportException("The server pack has more than one installer jar: " + found
                    + ". Set it up by hand.");
        }
        return found.isEmpty() ? null : found.get(0);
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
