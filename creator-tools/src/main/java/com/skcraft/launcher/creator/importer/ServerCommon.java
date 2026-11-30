package com.skcraft.launcher.creator.importer;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;

/** Steps shared by both ways of setting up a server (official server pack, built from the modpack). */
final class ServerCommon {

    static final String EULA_URL = "https://aka.ms/MinecraftEULA";
    static final String DEFAULT_PROPERTIES = "# Minimal server.properties; the server fills in the rest on first start.\n"
            + "motd=A Minecraft Server\n";

    private ServerCommon() {
    }

    /**
     * Refuses a target that exists and is not an empty folder, so no server or world is overwritten.
     *
     * @param target the server folder
     * @throws ImportException if it is a file or not empty
     */
    static void checkTarget(File target) throws ImportException {
        String[] existing = target.list();
        if (target.exists() && (existing == null || existing.length > 0)) {
            throw new ImportException("The server folder " + target + " already exists and is not empty. "
                    + "Pick a new folder so no existing server or world is overwritten.");
        }
    }

    /**
     * Runs {@code java -version} and returns the executable plus its first output line.
     *
     * @param runner runs the command
     * @param java the Java executable
     * @param target an existing folder to use as working directory
     * @return a description for the report
     * @throws InterruptedException if cancelled
     */
    static String javaVersion(CommandRunner runner, String java, File target) throws InterruptedException {
        File log = new File(target, "java-version.log");
        try {
            runner.run(Arrays.asList(java, "-version"), target, log, 30);
            List<String> lines = Files.readAllLines(log.toPath(), StandardCharsets.UTF_8);
            return lines.isEmpty() ? java : java + ": " + lines.get(0);
        } catch (IOException e) {
            return java + " (version unknown: " + e.getMessage() + ")";
        } finally {
            log.delete();
        }
    }

    /**
     * server.properties (copied from default-server.properties, else a minimal one if none), eula.txt (only if
     * accepted) and the executable bit on run.sh.
     *
     * @param target the server folder
     * @param acceptEula true to write {@code eula=true}
     * @return true if eula.txt was written
     * @throws IOException on write errors
     */
    static boolean finish(File target, boolean acceptEula) throws IOException {
        File props = new File(target, "server.properties");
        File defaults = new File(target, "default-server.properties");
        if (!props.exists()) {
            if (defaults.isFile()) {
                Files.copy(defaults.toPath(), props.toPath());
            } else {
                Files.write(props.toPath(), DEFAULT_PROPERTIES.getBytes(StandardCharsets.UTF_8));
            }
        }
        boolean eula = writeEula(target, acceptEula);
        new File(target, "run.sh").setExecutable(true, false);
        return eula;
    }

    private static boolean writeEula(File target, boolean acceptEula) throws IOException {
        if (!acceptEula) {
            return false;
        }
        String text = "#By changing the setting below to TRUE you are indicating your agreement to the Minecraft EULA ("
                + EULA_URL + ").\neula=true\n";
        Files.write(new File(target, "eula.txt").toPath(), text.getBytes(StandardCharsets.UTF_8));
        return true;
    }
}
