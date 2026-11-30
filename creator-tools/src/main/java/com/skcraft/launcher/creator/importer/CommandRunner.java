package com.skcraft.launcher.creator.importer;

import java.io.File;
import java.io.IOException;
import java.util.List;

/** Runs an external command; a seam so tests can fake it. */
public interface CommandRunner {

    /**
     * Runs a command, sending stdout and stderr to a log file.
     *
     * @param command the command line
     * @param cwd working directory
     * @param log file receiving the combined output
     * @param timeoutSeconds kill the process after this long
     * @return the exit code
     * @throws IOException if the process cannot start or times out
     * @throws InterruptedException if the calling thread is cancelled (the process is killed)
     */
    int run(List<String> command, File cwd, File log, long timeoutSeconds) throws IOException, InterruptedException;
}
