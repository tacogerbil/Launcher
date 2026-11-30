package com.skcraft.launcher.creator.importer;

import java.util.ArrayList;
import java.util.List;

/** What a server built from the modpack contains; renders the extra report lines. Pure. */
public final class ServerBuildSummary {

    private static final int LIST_LIMIT = 1000;

    private final String loader;
    private final int included;
    private final int overrideFiles;
    private final List<String> clientOnly;
    private final List<String> unknown;
    private final List<String> missing;
    private final List<String> notes = new ArrayList<>();

    /**
     * @param loader loader label, e.g. "Fabric 0.15.11", or null for none
     * @param included number of mod/config files downloaded
     * @param overrideFiles number of override files copied
     * @param filtered the filter result (client-only, unknown and missing names)
     * @param failed names of files that were meant to be included but could not be downloaded
     */
    public ServerBuildSummary(String loader, int included, int overrideFiles, ServerModFilter.Result filtered,
                              List<String> failed) {
        this.loader = loader;
        this.included = included;
        this.overrideFiles = overrideFiles;
        this.clientOnly = filtered.getClientOnly();
        this.unknown = filtered.getUnknown();
        this.missing = new ArrayList<>(filtered.getMissing());
        this.missing.addAll(failed);
    }

    /** @param note an extra line, e.g. that the side lookup failed */
    public void addNote(String note) {
        notes.add(note);
    }

    /** @return the report lines */
    public String render() {
        StringBuilder sb = new StringBuilder();
        sb.append("loader:    ").append(loader != null ? loader : "none (vanilla)").append('\n');
        for (String n : notes) {
            sb.append("note:      ").append(n).append('\n');
        }
        sb.append("files:     ").append(included).append(" included, ").append(clientOnly.size()).append(" skipped (client-only), ")
                .append(unknown.size()).append(" side unknown, ").append(missing.size()).append(" missing; ")
                .append(overrideFiles).append(" override files copied\n");
        list(sb, "SKIPPED (client-only)", clientOnly);
        list(sb, "SIDE UNKNOWN (included; remove if the server crashes on start)", unknown);
        list(sb, "MISSING (get these by hand into the server folder)", missing);
        return sb.toString();
    }

    private static void list(StringBuilder sb, String title, List<String> names) {
        if (names.isEmpty()) {
            return;
        }
        sb.append('\n').append(title).append('\n');
        for (int i = 0; i < names.size() && i < LIST_LIMIT; i++) {
            sb.append("- ").append(names.get(i)).append('\n');
        }
        if (names.size() > LIST_LIMIT) {
            sb.append("- ... and ").append(names.size() - LIST_LIMIT).append(" more\n");
        }
    }
}
