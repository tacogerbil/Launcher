package com.skcraft.launcher.creator.importer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;

/** Installs the mod loader's server into a folder: downloads the installer and runs it. */
final class ServerLoaderInstaller {

    static final String FABRIC_INSTALLERS = "https://meta.fabricmc.net/v2/versions/installer";
    private static final long TIMEOUT_SECONDS = ServerSetup.INSTALLER_TIMEOUT_SECONDS;
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final HttpFetcher http;
    private final CommandRunner runner;
    private final String java;

    ServerLoaderInstaller(HttpFetcher http, CommandRunner runner, String java) {
        this.http = http;
        this.runner = runner;
        this.java = java;
    }

    /**
     * Downloads and runs the loader installer, logging to {@code installer-run.log}.
     *
     * @param loader the loader (not Quilt)
     * @param target the server folder
     * @return the installer jar's file name
     * @throws IOException if the download or the installer fails
     * @throws InterruptedException if cancelled
     */
    String install(LoaderSpec loader, File target) throws IOException, InterruptedException {
        boolean fabric = loader.getType() == LoaderSpec.Type.FABRIC;
        String url = fabric ? latestStableFabricInstaller(http.getText(FABRIC_INSTALLERS)) : loader.getDownloadUrl();
        if (url == null || !url.startsWith("https://")) {
            throw new IOException("Refusing to download the loader installer over a non-https URL: " + url);
        }
        String name = url.substring(url.lastIndexOf('/') + 1);
        http.download(url, new File(target, name));
        List<String> command = fabric ? fabricCommand(java, name, loader) : forgeCommand(java, name);
        File log = new File(target, "installer-run.log");
        int code;
        try {
            code = runner.run(command, target, log, TIMEOUT_SECONDS);
        } catch (IOException e) {
            throw new IOException("Installer did not finish (" + e.getMessage() + "). See " + log);
        }
        if (code != 0) {
            throw new IOException("Installer exited with code " + code + ". See " + log);
        }
        if (fabric && !new File(target, "run.sh").exists()) {
            writeFabricScripts(target);
        }
        return name;
    }

    /**
     * @param java Java executable
     * @param installer installer jar file name
     * @return the Forge/NeoForge server install command
     */
    static List<String> forgeCommand(String java, String installer) {
        return Arrays.asList(java, "-jar", installer, "--installServer");
    }

    /**
     * @param java Java executable
     * @param installer installer jar file name
     * @param loader the Fabric loader and Minecraft version
     * @return the Fabric server install command
     */
    static List<String> fabricCommand(String java, String installer, LoaderSpec loader) {
        return Arrays.asList(java, "-jar", installer, "server", "-mcversion", loader.getMinecraftVersion(),
                "-loader", loader.getVersion(), "-downloadMinecraft");
    }

    /**
     * @param json the Fabric meta installer list
     * @return the {@code url} of the first entry with {@code "stable": true}
     * @throws IOException if there is none
     */
    static String latestStableFabricInstaller(String json) throws IOException {
        for (JsonNode entry : MAPPER.readTree(json)) {
            String url = entry.path("url").asText("");
            if (entry.path("stable").asBoolean(false) && url.startsWith("https://")) {
                return url;
            }
        }
        throw new IOException("Fabric meta lists no stable installer.");
    }

    private static void writeFabricScripts(File target) throws IOException {
        String line = "java -Xmx4G -jar fabric-server-launch.jar nogui";
        File sh = new File(target, "run.sh");
        Files.write(sh.toPath(), ("#!/bin/sh\n" + line + "\n").getBytes(StandardCharsets.UTF_8));
        sh.setExecutable(true, false);
        Files.write(new File(target, "run.bat").toPath(), (line + "\r\npause\r\n").getBytes(StandardCharsets.UTF_8));
    }
}
