package com.skcraft.launcher.creator.importer;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.Value;

import java.io.IOException;
import java.util.Locale;

/**
 * Finds the official server pack of a CurseForge modpack zip. The zip's manifest has no project id and the
 * fingerprint endpoints do not know modpacks, so: search by manifest name, then pick the file whose SHA-1 equals
 * the local zip's. Pure logic over {@link CurseForgeApi}.
 */
public class ServerPackFinder {

    private static final int PAGE_SIZE = 50;
    private static final int MAX_PAGES = 10;
    private static final int MAX_QUERIES = 6;

    /** Outcome of a lookup: either {@code pack} is set, or {@code message} says why not. */
    @Value
    public static class Result {
        ServerPackInfo pack;
        String message;
        /** True if the lookup itself broke (network, API key), false if it ran and found nothing. */
        boolean failed;
        /** True if several projects hold this zip and none could be told apart by name. */
        boolean ambiguous;
    }

    private final CurseForgeApi api;

    public ServerPackFinder(CurseForgeApi api) {
        this.api = api;
    }

    /**
     * Looks up the server pack of a pack zip on disk.
     *
     * @param plan the parsed manifest of the zip
     * @param zip the zip file
     * @return the result (a failed result if the zip cannot be read)
     */
    public Result find(ImportPlan plan, java.io.File zip) {
        try {
            return find(plan.getName(), FileHashes.sha1(zip), zip.length());
        } catch (IOException e) {
            return new Result(null, "cannot read " + zip.getName() + ": " + e.getMessage(), true, false);
        }
    }

    /**
     * Looks up the server pack. Never throws for API trouble; that becomes a failed result.
     *
     * @param manifestName the manifest's pack name, used as the search text
     * @param zipSha1 SHA-1 of the local zip (any case)
     * @param zipLength size of the local zip in bytes
     * @return the result
     */
    public Result find(String manifestName, String zipSha1, long zipLength) {
        try {
            String sha1 = zipSha1.toLowerCase(Locale.ROOT);
            java.util.Set<Long> seen = new java.util.HashSet<>();
            for (String query : queries(manifestName)) {
                java.util.List<Match> matches = new java.util.ArrayList<>();
                for (JsonNode mod : api.searchModpacks(query)) {
                    JsonNode file = seen.add(mod.path("id").asLong()) ? findFile(mod, sha1, zipLength) : null;
                    if (file != null) {
                        matches.add(new Match(mod, file));
                    }
                }
                if (!matches.isEmpty()) {
                    return choose(manifestName, matches);
                }
            }
            return new Result(null, "no CurseForge modpack has a file identical to this zip", false, false);
        } catch (IOException | RuntimeException e) {
            return new Result(null, String.valueOf(e.getMessage()), true, false);
        }
    }

    private static final class Match {
        final JsonNode mod;
        final JsonNode file;

        Match(JsonNode mod, JsonNode file) {
            this.mod = mod;
            this.file = file;
        }
    }

    /** A single match is taken; among several, only exactly one whose normalized name equals the manifest's. */
    private Result choose(String manifestName, java.util.List<Match> matches) throws IOException {
        if (matches.size() == 1) {
            return fromFile(matches.get(0).mod, matches.get(0).file);
        }
        String wanted = normalize(manifestName);
        java.util.List<Match> exact = new java.util.ArrayList<>();
        for (Match m : matches) {
            if (normalize(m.mod.path("name").asText("")).equals(wanted)) {
                exact.add(m);
            }
        }
        if (exact.size() == 1) {
            return fromFile(exact.get(0).mod, exact.get(0).file);
        }
        StringBuilder names = new StringBuilder();
        for (Match m : matches) {
            names.append(names.length() > 0 ? ", " : "").append(m.mod.path("name").asText("?"))
                    .append(" (id ").append(m.mod.path("id").asLong()).append(')');
        }
        return new Result(null, "ambiguous: " + matches.size() + " projects hold a file identical to this zip and none"
                + " is the only exact name match: " + names, false, true);
    }

    /** @return the text lowercased with everything but letters and digits removed */
    static String normalize(String name) {
        return name == null ? "" : name.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{Nd}]", "");
    }

    /**
     * Search texts to try, most specific first. CurseForge's search wants every word to match, and manifest names
     * often carry extra words ("..._Beta_DH_Edition") the project name lacks, so trailing words are dropped one by one.
     *
     * @param name the manifest name
     * @return the queries, at most {@value #MAX_QUERIES}
     */
    static java.util.List<String> queries(String name) {
        java.util.List<String> out = new java.util.ArrayList<>();
        out.add(name);
        String[] words = name.replaceAll("[_\\-]+", " ").trim().split("\\s+");
        for (int n = words.length; n >= 1 && out.size() < MAX_QUERIES; n--) {
            String q = String.join(" ", java.util.Arrays.copyOf(words, n));
            if (!out.contains(q)) {
                out.add(q);
            }
        }
        return out;
    }

    private JsonNode findFile(JsonNode mod, String sha1, long length) throws IOException {
        JsonNode hit = matchIn(mod.path("latestFiles"), sha1, length);
        long modId = mod.path("id").asLong();
        for (int page = 0; hit == null && page < MAX_PAGES && modId > 0; page++) {
            JsonNode files = api.getModFiles(modId, page * PAGE_SIZE, PAGE_SIZE);
            hit = matchIn(files, sha1, length);
            if (files.size() < PAGE_SIZE) {
                break;
            }
        }
        return hit;
    }

    private static JsonNode matchIn(JsonNode files, String sha1, long length) {
        for (JsonNode file : files) {
            long fileLength = file.path("fileLength").asLong(0);
            if (sha1.equals(sha1Of(file)) && (fileLength == 0 || length <= 0 || fileLength == length)) {
                return file;
            }
        }
        return null;
    }

    private Result fromFile(JsonNode mod, JsonNode file) throws IOException {
        long modId = mod.path("id").asLong();
        long serverId = file.path("serverPackFileId").asLong(0);
        if (serverId <= 0) {
            return new Result(null, "the pack file is on CurseForge but has no server pack", false, false);
        }
        JsonNode sp = api.getFile(modId, serverId);
        String site = mod.path("links").path("websiteUrl").asText("https://www.curseforge.com/minecraft/modpacks");
        String url = sp.path("downloadUrl").isNull() ? null : sp.path("downloadUrl").asText(null);
        ServerPackInfo info = new ServerPackInfo(modId, serverId, sp.path("fileName").asText(),
                sp.path("fileLength").asLong(0), sha1Of(sp), url == null || url.isEmpty() ? null : url,
                site + "/files/" + serverId, mod.path("name").asText(""), authors(mod), mod.path("links").path("websiteUrl").asText(""));
        return new Result(info, null, false, false);
    }

    private static String authors(JsonNode mod) {
        StringBuilder sb = new StringBuilder();
        for (JsonNode a : mod.path("authors")) {
            String n = a.path("name").asText("");
            if (!n.isEmpty()) {
                sb.append(sb.length() > 0 ? ", " : "").append(n);
            }
        }
        return sb.toString();
    }

    static String sha1Of(JsonNode file) {
        for (JsonNode h : file.path("hashes")) {
            if (h.path("algo").asInt() == 1) {
                return h.path("value").asText("").toLowerCase(Locale.ROOT);
            }
        }
        return null;
    }
}
