package com.skcraft.launcher.creator.importer;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Decides which planned files go on a server. Pure: no I/O. */
public final class ServerModFilter {

    /** The outcome of filtering. */
    public static final class Result {
        private final List<PlannedFile> include = new ArrayList<>();
        private final List<String> clientOnly = new ArrayList<>();
        private final List<String> unknown = new ArrayList<>();
        private final List<String> missing = new ArrayList<>();

        /** @return files to download onto the server */
        public List<PlannedFile> getInclude() {
            return include;
        }

        /** @return names of files left out because they are client-only */
        public List<String> getClientOnly() {
            return clientOnly;
        }

        /** @return names of included files whose side Modrinth could not tell */
        public List<String> getUnknown() {
            return unknown;
        }

        /** @return names of files that have no download URL ("get these by hand") */
        public List<String> getMissing() {
            return missing;
        }
    }

    private ServerModFilter() {
    }

    /**
     * @param plan the resolved plan
     * @return SHA-1 hashes (lowercase, no duplicates) of the mods whose side is worth looking up: those not already
     *         flagged unsupported by the index
     */
    public static Set<String> hashesToLookUp(ImportPlan plan) {
        Set<String> hashes = new LinkedHashSet<>();
        for (PlannedFile f : candidates(plan)) {
            if (isMod(f) && !f.isServerUnsupported() && f.getSha1() != null) {
                hashes.add(f.getSha1().toLowerCase(Locale.ROOT));
            }
        }
        return hashes;
    }

    /**
     * @param plan the resolved plan
     * @param sides Modrinth server_side by lowercase SHA-1 (empty if the lookup failed or found nothing)
     * @return what to include, skip and report
     */
    public static Result filter(ImportPlan plan, Map<String, String> sides) {
        Result r = new Result();
        for (PlannedFile f : candidates(plan)) {
            String label = f.getPath();
            if (f.isServerUnsupported() || isClientContent(f)) {
                r.clientOnly.add(label);
                continue;
            }
            String side = isMod(f) && f.getSha1() != null ? sides.get(f.getSha1().toLowerCase(Locale.ROOT)) : null;
            if ("unsupported".equals(side)) {
                r.clientOnly.add(label);
                continue;
            }
            r.include.add(f);
            if (isMod(f) && side == null) {
                r.unknown.add(label);
            }
        }
        for (PlannedFile f : plan.getManual()) {
            if (!isClientContent(f)) {
                r.missing.add(f.getName() + " (" + f.getNote() + ")");
            }
        }
        return r;
    }

    private static List<PlannedFile> candidates(ImportPlan plan) {
        List<PlannedFile> all = new ArrayList<>(plan.getDownloads());
        all.addAll(plan.getServerOnly());
        return all;
    }

    private static boolean isMod(PlannedFile f) {
        return f.getPath() != null && f.getPath().startsWith("mods/");
    }

    /** Resource packs and shader packs are never copied to a server. */
    private static boolean isClientContent(PlannedFile f) {
        String p = f.getPath() == null ? "" : f.getPath();
        return p.startsWith("resourcepacks/") || p.startsWith("shaderpacks/");
    }
}
