package com.skcraft.launcher.creator.importer;

import com.fasterxml.jackson.databind.JsonNode;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Turns the unresolved CurseForge references of a plan into download and manual-download entries.
 */
public class CurseForgeResolver {

    static final int BATCH = 50;
    private static final Map<Integer, String> FOLDERS = new HashMap<>();

    static {
        FOLDERS.put(6, "mods");
        FOLDERS.put(12, "resourcepacks");
        FOLDERS.put(6552, "shaderpacks");
        FOLDERS.put(17, "saves");
        FOLDERS.put(6945, "datapacks");
    }

    private final CurseForgeApi api;
    private final java.util.function.Function<java.util.Collection<String>, Map<String, String>> modrinth;

    /**
     * @param api the CurseForge API
     * @param modrinth looks up blocked files on Modrinth by SHA-1 (throws {@link java.io.UncheckedIOException} on failure)
     */
    public CurseForgeResolver(CurseForgeApi api,
                              java.util.function.Function<java.util.Collection<String>, Map<String, String>> modrinth) {
        this.api = api;
        this.modrinth = modrinth;
    }

    /**
     * Resolves every {@link CurseRef} of the plan, filling its downloads and manual lists.
     *
     * @param plan the plan to update
     * @throws IOException on API failure
     * @throws ImportException if the API returns unusable data
     */
    public void resolve(ImportPlan plan) throws IOException, ImportException {
        Map<Long, JsonNode> files = fetch(fileIds(plan.getCurseRefs()), true);
        Set<Long> modIds = new LinkedHashSet<>();
        for (CurseRef ref : plan.getCurseRefs()) {
            JsonNode file = files.get(ref.getFileId());
            modIds.add(file != null ? file.path("modId").asLong(ref.getProjectId()) : ref.getProjectId());
        }
        Map<Long, JsonNode> mods = fetch(new ArrayList<>(modIds), false);

        java.util.List<PlannedFile> blocked = new ArrayList<>();
        for (CurseRef ref : plan.getCurseRefs()) {
            JsonNode file = files.get(ref.getFileId());
            if (file == null) {
                plan.getManual().add(unknown(ref));
            } else {
                add(plan, blocked, ref, file, mods.get(file.path("modId").asLong(ref.getProjectId())));
            }
        }
        plan.getCurseRefs().clear();
        resolveBlocked(plan, blocked);
    }

    private void resolveBlocked(ImportPlan plan, List<PlannedFile> blocked) throws IOException {
        Set<String> hashes = new LinkedHashSet<>();
        for (PlannedFile p : blocked) {
            if (p.getSha1() != null) {
                hashes.add(p.getSha1().toLowerCase(java.util.Locale.ROOT));
            }
        }
        Map<String, String> found;
        try {
            found = hashes.isEmpty() ? new HashMap<String, String>() : modrinth.apply(hashes);
        } catch (java.io.UncheckedIOException e) {
            throw e.getCause();
        }
        for (PlannedFile p : blocked) {
            DownloadChooser.Choice choice = DownloadChooser.pick(null, p.getSha1(), found);
            p.setSource(choice.source.toString());
            if (choice.source == DownloadChooser.Source.MODRINTH) {
                p.setUrl(choice.url);
                plan.getDownloads().add(p);
            } else {
                p.setNote("the author blocks third-party downloads and no Modrinth copy was found");
                plan.getManual().add(p);
            }
        }
    }

    private static List<Long> fileIds(List<CurseRef> refs) {
        Set<Long> ids = new LinkedHashSet<>();
        for (CurseRef ref : refs) {
            ids.add(ref.getFileId());
        }
        return new ArrayList<>(ids);
    }

    private Map<Long, JsonNode> fetch(List<Long> ids, boolean files) throws IOException {
        Map<Long, JsonNode> result = new HashMap<>();
        for (int i = 0; i < ids.size(); i += BATCH) {
            List<Long> batch = ids.subList(i, Math.min(ids.size(), i + BATCH));
            for (JsonNode item : files ? api.getFiles(batch) : api.getMods(batch)) {
                result.put(item.path("id").asLong(), item);
            }
        }
        return result;
    }

    private static PlannedFile unknown(CurseRef ref) {
        PlannedFile p = new PlannedFile();
        p.setName("project " + ref.getProjectId() + " file " + ref.getFileId());
        p.setPath("(unknown)");
        p.setSource("manual");
        p.setPageUrl("https://www.curseforge.com/projects/" + ref.getProjectId());
        p.setRequired(ref.isRequired());
        p.setNote("CurseForge did not return this file (removed or unavailable)");
        return p;
    }

    private static void add(ImportPlan plan, List<PlannedFile> blocked, CurseRef ref, JsonNode file, JsonNode mod) throws ImportException {
        PlannedFile p = new PlannedFile();
        String fileName = file.path("fileName").asText("");
        p.setName(fileName);
        p.setRequired(ref.isRequired());
        p.setSha1(sha1(file));
        p.setPageUrl(mod != null ? mod.path("links").path("websiteUrl").asText(null) : null);

        String folder = mod != null ? FOLDERS.get(mod.path("classId").asInt()) : "mods";
        if (fileName.isEmpty() || fileName.contains("/") || fileName.contains("\\")) {
            throw new ImportException("CurseForge returned an unsafe file name: '" + fileName + "'");
        }
        p.setPath(folder != null ? folder + "/" + fileName : "(unsupported content type)/" + fileName);

        JsonNode url = file.path("downloadUrl");
        if (folder == null) {
            p.setSource("manual");
            p.setNote("content type " + mod.path("classId").asInt() + " is not supported by the importer");
            plan.getManual().add(p);
        } else if (url.isTextual()) {
            p.setUrl(PackPaths.safeUrl(DownloadChooser.pick(url.asText(), p.getSha1(), null).url));
            p.setSource(DownloadChooser.Source.CURSEFORGE.toString());
            plan.getDownloads().add(p);
        } else {
            blocked.add(p);
        }
    }

    private static String sha1(JsonNode file) {
        for (JsonNode hash : file.path("hashes")) {
            if (hash.path("algo").asInt() == 1) {
                return hash.path("value").asText(null);
            }
        }
        return null;
    }
}
