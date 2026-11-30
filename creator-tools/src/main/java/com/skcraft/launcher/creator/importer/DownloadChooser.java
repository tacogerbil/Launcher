package com.skcraft.launcher.creator.importer;

import java.util.Map;

/**
 * Decides where a file is fetched from. Order: CurseForge URL, then a Modrinth match by SHA-1, else manual. Pure.
 */
public final class DownloadChooser {

    /** Where a file comes from. */
    public enum Source {
        CURSEFORGE("CurseForge"), MODRINTH("Modrinth"), MANUAL("manual");

        private final String label;

        Source(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** The decision: a source and, unless manual, the URL. */
    public static final class Choice {
        public final Source source;
        public final String url;

        Choice(Source source, String url) {
            this.source = source;
            this.url = url;
        }
    }

    private DownloadChooser() {
    }

    /**
     * Picks the download source.
     *
     * @param curseUrl the CurseForge downloadUrl, or null if the author blocks downloads
     * @param sha1 the file's SHA-1, or null
     * @param modrinthBySha1 Modrinth file URLs keyed by lowercase SHA-1 (may be null or empty)
     * @return the choice
     */
    public static Choice pick(String curseUrl, String sha1, Map<String, String> modrinthBySha1) {
        if (curseUrl != null && !curseUrl.isEmpty()) {
            return new Choice(Source.CURSEFORGE, curseUrl);
        }
        if (sha1 != null && modrinthBySha1 != null) {
            String url = modrinthBySha1.get(sha1.toLowerCase(java.util.Locale.ROOT));
            if (url != null) {
                return new Choice(Source.MODRINTH, url);
            }
        }
        return new Choice(Source.MANUAL, null);
    }
}
