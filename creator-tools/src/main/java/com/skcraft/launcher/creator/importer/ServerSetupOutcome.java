package com.skcraft.launcher.creator.importer;

import lombok.Getter;
import lombok.Setter;

import java.io.File;

/** What happened while setting up a server; rendered as the "SERVER SETUP" report section. */
@Getter
@Setter
public class ServerSetupOutcome {

    private final File target;
    /** Name of the loader installer that was run, or null if the pack had none. */
    private String installer;
    private String javaVersion;
    private boolean eulaWritten;
    private File log;
    /** Failure reason, or null on success. */
    private String error;
    /** True if the server was built from the modpack rather than from an official server pack. */
    private boolean fromModpack;
    /** Set when nothing was done on purpose (e.g. unsupported loader); not an error. */
    private String skippedReason;
    private ServerBuildSummary summary;

    /** @param target the server folder */
    public ServerSetupOutcome(File target) {
        this.target = target;
    }

    /**
     * @param target the server folder
     * @param reason why nothing was attempted
     * @return a failed outcome
     */
    public static ServerSetupOutcome failed(File target, String reason) {
        ServerSetupOutcome o = new ServerSetupOutcome(target);
        o.error = reason;
        return o;
    }

    /**
     * @param target the server folder
     * @param reason why nothing was done
     * @return an outcome that is not an error but did nothing
     */
    public static ServerSetupOutcome skipped(File target, String reason) {
        ServerSetupOutcome o = new ServerSetupOutcome(target);
        o.fromModpack = true;
        o.skippedReason = reason;
        return o;
    }

    /** @return true if setup finished without error */
    public boolean isOk() {
        return error == null;
    }

    /**
     * Renders the report section body.
     *
     * @return text for the "SERVER SETUP" section
     */
    public String render() {
        StringBuilder sb = new StringBuilder();
        if (skippedReason != null) {
            return "not done: " + skippedReason + "\nbuilt from the modpack (unofficial); nothing was written to " + target + "\n";
        }
        sb.append(isOk() ? "done\n" : "FAILED: " + error + "\n");
        if (fromModpack) {
            sb.append("source:    built from the modpack (unofficial)\n");
        }
        sb.append("target:    ").append(target.getAbsolutePath()).append('\n');
        if (installer != null) {
            sb.append("installer: ").append(installer).append('\n');
        } else if (isOk()) {
            sb.append("installer: none found in the server pack, install step skipped\n");
        }
        if (javaVersion != null) {
            sb.append("java:      ").append(javaVersion).append('\n');
        }
        if (log != null) {
            sb.append("log:       ").append(log.getAbsolutePath()).append('\n');
        }
        if (summary != null) {
            sb.append(summary.render());
        }
        if (isOk()) {
            sb.append(eulaWritten ? "eula:      accepted (eula.txt written)\n"
                    : "eula:      not accepted: accept the EULA in eula.txt before first start\n");
            sb.append("start:     ./run.sh (Linux/macOS) or run.bat (Windows), from the target folder\n");
        }
        return sb.toString();
    }
}
