package com.skcraft.launcher.creator.importer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.skcraft.launcher.util.HttpRequest;

import java.io.IOException;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Finds files on Modrinth by SHA-1 (POST /v2/version_files). Used for CurseForge files that block third-party downloads.
 */
public class ModrinthLookup implements SideLookup {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final String API = "https://api.modrinth.com/v2/";
    private static final int BATCH = 100;

    /**
     * One batched lookup.
     *
     * @param sha1s the hashes
     * @return download URL by lowercase SHA-1, only for hashes that matched
     * @throws IOException on HTTP failure
     */
    public Map<String, String> lookup(Collection<String> sha1s) throws IOException {
        if (sha1s.isEmpty()) {
            return new HashMap<>();
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("hashes", sha1s);
        body.put("algorithm", "sha1");
        try (HttpRequest request = HttpRequest.post(HttpRequest.url(API + "version_files"))) {
            request.header("User-Agent", "SKCraft-Creator-Tools-Importer").header("Accept", "application/json")
                    .bodyJson(body).execute().expectResponseCode(200);
            return parse(MAPPER.readTree(request.returnContent().asString("UTF-8")));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while contacting Modrinth", e);
        }
    }

    /**
     * Extracts file URLs from a version_files response (map of hash to version object).
     *
     * @param response the parsed response
     * @return URL by lowercase SHA-1
     */
    static Map<String, String> parse(JsonNode response) {
        Map<String, String> result = new HashMap<>();
        for (JsonNode version : response) {
            for (JsonNode file : version.path("files")) {
                String sha1 = file.path("hashes").path("sha1").asText(null);
                String url = file.path("url").asText(null);
                if (sha1 != null && url != null && url.startsWith("https://")) {
                    result.put(sha1.toLowerCase(java.util.Locale.ROOT), url);
                }
            }
        }
        return result;
    }

    @Override
    public Map<String, String> serverSides(Collection<String> sha1s) throws IOException {
        List<String> hashes = new ArrayList<>(sha1s);
        Map<String, String> projectBySha1 = new HashMap<>();
        for (int i = 0; i < hashes.size(); i += BATCH) {
            projectBySha1.putAll(projectIds(post(hashes.subList(i, Math.min(hashes.size(), i + BATCH)))));
        }
        List<String> ids = new ArrayList<>(new java.util.LinkedHashSet<>(projectBySha1.values()));
        Map<String, String> sideByProject = new HashMap<>();
        for (int i = 0; i < ids.size(); i += BATCH) {
            sideByProject.putAll(parseServerSides(getProjects(ids.subList(i, Math.min(ids.size(), i + BATCH)))));
        }
        Map<String, String> result = new HashMap<>();
        for (Map.Entry<String, String> e : projectBySha1.entrySet()) {
            String side = sideByProject.get(e.getValue());
            if (side != null) {
                result.put(e.getKey(), side);
            }
        }
        return result;
    }

    private JsonNode post(List<String> hashes) throws IOException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("hashes", hashes);
        body.put("algorithm", "sha1");
        try (HttpRequest request = HttpRequest.post(HttpRequest.url(API + "version_files"))) {
            request.header("User-Agent", "SKCraft-Creator-Tools-Importer").header("Accept", "application/json")
                    .bodyJson(body).execute().expectResponseCode(200);
            return MAPPER.readTree(request.returnContent().asString("UTF-8"));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while contacting Modrinth", e);
        }
    }

    private JsonNode getProjects(List<String> ids) throws IOException {
        String json = MAPPER.writeValueAsString(ids);
        try (HttpRequest request = HttpRequest.get(HttpRequest.url(API + "projects?ids=" + URLEncoder.encode(json, "UTF-8")))) {
            request.header("User-Agent", "SKCraft-Creator-Tools-Importer").header("Accept", "application/json")
                    .execute().expectResponseCode(200);
            return MAPPER.readTree(request.returnContent().asString("UTF-8"));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while contacting Modrinth", e);
        }
    }

    /**
     * Maps each SHA-1 of a version_files response to the project id of its version.
     *
     * @param response the parsed response (hash to version object)
     * @return project id by lowercase SHA-1
     */
    static Map<String, String> projectIds(JsonNode response) {
        Map<String, String> result = new HashMap<>();
        java.util.Iterator<Map.Entry<String, JsonNode>> it = response.fields();
        while (it.hasNext()) {
            Map.Entry<String, JsonNode> e = it.next();
            String project = e.getValue().path("project_id").asText(null);
            if (project != null) {
                result.put(e.getKey().toLowerCase(java.util.Locale.ROOT), project);
            }
        }
        return result;
    }

    /**
     * Reads {@code server_side} from a projects response.
     *
     * @param projects the parsed response (array of project objects)
     * @return server_side by project id
     */
    static Map<String, String> parseServerSides(JsonNode projects) {
        Map<String, String> result = new HashMap<>();
        for (JsonNode p : projects) {
            String id = p.path("id").asText(null);
            String side = p.path("server_side").asText(null);
            if (id != null && side != null) {
                result.put(id, side);
            }
        }
        return result;
    }
}
