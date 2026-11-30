package com.skcraft.launcher.creator.importer;

import java.io.File;

/** What happened with the server pack during an import, and how it reads in the report. Pure. */
public final class ServerPackOutcome {

    private enum Kind { NOT_CHECKED, NONE, LOOKUP_FAILED, AMBIGUOUS, FOUND, DOWNLOADED, DOWNLOAD_FAILED }

    private final Kind kind;
    private final String message;
    private final ServerPackInfo info;
    private final File file;

    private ServerPackOutcome(Kind kind, String message, ServerPackInfo info, File file) {
        this.kind = kind;
        this.message = message;
        this.info = info;
        this.file = file;
    }

    /** @return outcome for Modrinth packs and bare manifests */
    public static ServerPackOutcome notChecked() {
        return new ServerPackOutcome(Kind.NOT_CHECKED, null, null, null);
    }

    /**
     * @param result a finder result
     * @return the outcome before any download
     */
    public static ServerPackOutcome fromLookup(ServerPackFinder.Result result) {
        if (result.getPack() != null) {
            return new ServerPackOutcome(Kind.FOUND, null, result.getPack(), null);
        }
        if (result.isAmbiguous()) {
            return new ServerPackOutcome(Kind.AMBIGUOUS, result.getMessage(), null, null);
        }
        return new ServerPackOutcome(result.isFailed() ? Kind.LOOKUP_FAILED : Kind.NONE, result.getMessage(), null, null);
    }

    /**
     * @param downloaded the verified file
     * @return this outcome, downloaded
     */
    public ServerPackOutcome downloaded(File downloaded) {
        return new ServerPackOutcome(Kind.DOWNLOADED, null, info, downloaded);
    }

    /**
     * @param reason why it failed
     * @return this outcome, with a failed download
     */
    public ServerPackOutcome downloadFailed(String reason) {
        return new ServerPackOutcome(Kind.DOWNLOAD_FAILED, reason, info, null);
    }

    /** @return the server pack to download, or null if none was found */
    public ServerPackInfo getInfo() {
        return kind == Kind.FOUND ? info : null;
    }

    /** @return the downloaded server pack zip, or null if it was not downloaded */
    public File getDownloadedFile() {
        return kind == Kind.DOWNLOADED ? file : null;
    }

    /**
     * Renders the report section body.
     *
     * @return text for the "SERVER PACK" section
     */
    public String render() {
        switch (kind) {
            case NOT_CHECKED:
                return "not checked (needs a CurseForge pack zip)\n";
            case NONE:
                return "none published (" + message + ")\n";
            case AMBIGUOUS:
                return "no server pack chosen, " + message + "\n";
            case LOOKUP_FAILED:
                return "lookup failed: " + message + "\n";
            case DOWNLOADED:
                return "downloaded: " + file.getAbsolutePath() + "\n" + describe() + "SHA-1 verified.\n";
            case DOWNLOAD_FAILED:
                return "found, but the download failed: " + message + "\n" + describe() + manualLine();
            default:
                return "found\n" + describe() + manualLine();
        }
    }

    private String describe() {
        return provenance() + info.getFileName() + " (" + info.getLength() / (1024 * 1024) + " MB), project " + info.getModId()
                + ", file " + info.getFileId() + "\n";
    }

    private String provenance() {
        if (info.getProjectName() == null || info.getProjectName().isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder("Official server pack from ").append(info.getProjectName());
        if (info.getAuthors() != null && !info.getAuthors().isEmpty()) {
            sb.append(" by ").append(info.getAuthors());
        }
        if (info.getWebsiteUrl() != null && !info.getWebsiteUrl().isEmpty()) {
            sb.append(" - ").append(info.getWebsiteUrl());
        }
        return sb.append('\n').toString();
    }

    private String manualLine() {
        if (info.getDownloadUrl() == null) {
            return "The author blocks third-party downloads. Download it yourself: " + info.getPageUrl() + "\n";
        }
        return "Page: " + info.getPageUrl() + "\n";
    }
}
