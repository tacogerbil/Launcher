package com.skcraft.launcher.creator.importer;

/**
 * Builds the plain-text summary written to IMPORT_REPORT.txt and shown to the user. Pure.
 */
public final class ImportReport {

    private ImportReport() {
    }

    /**
     * Builds the report text.
     *
     * @param plan the resolved plan
     * @param overrideFiles number of override files extracted
     * @return the report
     */
    public static String build(ImportPlan plan, int overrideFiles) {
        return build(plan, overrideFiles, ServerPackOutcome.notChecked());
    }

    /**
     * Builds the report text including the server pack section.
     *
     * @param plan the resolved plan
     * @param overrideFiles number of override files extracted
     * @param serverPack what happened with the server pack
     * @return the report
     */
    public static String build(ImportPlan plan, int overrideFiles, ServerPackOutcome serverPack) {
        return build(plan, overrideFiles, serverPack, null);
    }

    /**
     * Builds the report text including the server pack and server setup sections.
     *
     * @param plan the resolved plan
     * @param overrideFiles number of override files extracted
     * @param serverPack what happened with the server pack
     * @param setup what happened with the server setup, or null if it was not requested
     * @return the report
     */
    public static String build(ImportPlan plan, int overrideFiles, ServerPackOutcome serverPack, ServerSetupOutcome setup) {
        StringBuilder sb = new StringBuilder();
        sb.append("Import report: ").append(plan.getTitle()).append(" (").append(plan.getFormat()).append(" pack)\n");
        sb.append("Minecraft ").append(plan.getMinecraftVersion()).append(", loader: ")
                .append(plan.getLoader() != null ? plan.getLoader() : "none (vanilla)").append("\n\n");
        sb.append("Files in manifest:        ").append(plan.getManifestFileCount()).append('\n');
        sb.append("Download at build time:   ").append(plan.getDownloads().size()).append('\n');
        sb.append("Manual download needed:   ").append(plan.getManual().size()).append('\n');
        sb.append("Skipped:                  ").append(plan.getSkipped().size()).append('\n');
        appendSources(sb, plan);
        sb.append("Override files extracted: ").append(overrideFiles).append("\n");

        if (!plan.getManual().isEmpty()) {
            sb.append("\nFILES YOU MUST DOWNLOAD YOURSELF\n");
            sb.append("Save each one at the path shown, below the pack's src folder.\n");
            for (PlannedFile f : plan.getManual()) {
                sb.append("\n- ").append(f.getName()).append(f.isRequired() ? "" : "  [optional]").append('\n');
                sb.append("    reason: ").append(f.getNote()).append('\n');
                sb.append("    page:   ").append(f.getPageUrl() != null ? f.getPageUrl() : "(unknown)").append('\n');
                sb.append("    save as: src/").append(f.getPath()).append('\n');
            }
        }
        appendOptional(sb, plan);
        sb.append("\nSERVER PACK\n").append(serverPack.render());
        if (setup != null) {
            sb.append("\nSERVER SETUP\n").append(setup.render());
        }
        if (!plan.getSkipped().isEmpty()) {
            sb.append("\nSKIPPED\n");
            for (String s : plan.getSkipped()) {
                sb.append("- ").append(s).append('\n');
            }
        }
        return sb.toString();
    }

    private static void appendOptional(StringBuilder sb, ImportPlan plan) {
        boolean header = false;
        for (PlannedFile f : plan.getDownloads()) {
            if (!f.isRequired()) {
                sb.append(header ? "" : "\nOPTIONAL FILES (included anyway)\n").append("- ").append(f.getPath()).append('\n');
                header = true;
            }
        }
    }

    private static void appendSources(StringBuilder sb, ImportPlan plan) {
        java.util.Map<String, Integer> counts = new java.util.TreeMap<>();
        for (PlannedFile f : plan.getDownloads()) {
            String src = f.getSource() != null ? f.getSource() : "unknown";
            counts.put(src, counts.containsKey(src) ? counts.get(src) + 1 : 1);
        }
        for (java.util.Map.Entry<String, Integer> e : counts.entrySet()) {
            sb.append("  from ").append(e.getKey()).append(": ").append(e.getValue()).append('\n');
        }
    }

    /**
     * Builds the per-file source listing appended to the report file (not the dialog).
     *
     * @param plan the plan
     * @return one line per downloaded file
     */
    public static String fileList(ImportPlan plan) {
        StringBuilder sb = new StringBuilder("\nALL DOWNLOADED FILES (source)\n");
        for (PlannedFile f : plan.getDownloads()) {
            sb.append("- ").append(f.getPath()).append("  [").append(f.getSource()).append("]\n");
        }
        return sb.toString();
    }
}
