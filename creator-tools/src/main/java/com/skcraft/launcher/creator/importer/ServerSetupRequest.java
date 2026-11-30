package com.skcraft.launcher.creator.importer;

import lombok.Value;

import java.io.File;

/** The owner's choices for "set up a ready-to-run server". */
@Value
public class ServerSetupRequest {
    File targetDir;
    boolean acceptEula;
    /** True to build the server from the modpack even when an official server pack exists. */
    boolean forceBuildFromPack;

    /**
     * @param targetDir the new server folder
     * @param acceptEula true to write eula.txt
     */
    public ServerSetupRequest(File targetDir, boolean acceptEula) {
        this(targetDir, acceptEula, false);
    }

    /**
     * @param targetDir the new server folder
     * @param acceptEula true to write eula.txt
     * @param forceBuildFromPack true to skip the official server pack
     */
    public ServerSetupRequest(File targetDir, boolean acceptEula, boolean forceBuildFromPack) {
        this.targetDir = targetDir;
        this.acceptEula = acceptEula;
        this.forceBuildFromPack = forceBuildFromPack;
    }
}
