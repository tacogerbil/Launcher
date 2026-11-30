package com.skcraft.launcher.creator.branding;

import lombok.Value;

import java.util.List;

/** What "Build Launcher" produced. */
@Value
public class BuildResult {

    String version;
    List<EditionResult> editions;
    /** Human-readable lines, one per file written or skipped. */
    List<String> log;

    /** Text for the final dialog. */
    public String summary() {
        StringBuilder out = new StringBuilder();
        for (String line : log) {
            out.append(line).append('\n');
        }
        out.append("\nVersion: ").append(version);
        out.append("\n\nGive players these links (self-updating bootstraps):");
        for (EditionResult r : editions) {
            out.append("\n  ").append(r.getEdition().getStyle().getLabel())
                    .append(r.getEdition().isMain() ? " (main)" : "").append(": ").append(r.getBootstrapUrl());
        }
        out.append("\n\nPlain launcher jars:");
        for (EditionResult r : editions) {
            out.append("\n  ").append(r.getEdition().getStyle().getLabel()).append(": ").append(r.getLauncherUrl());
        }
        return out.toString();
    }
}
