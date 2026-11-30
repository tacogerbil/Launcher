package com.skcraft.launcher.creator.importer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.skcraft.launcher.util.HttpRequest;

import java.io.IOException;
import java.net.URLEncoder;
import java.util.Collections;
import java.util.List;

/**
 * HTTP implementation of {@link CurseForgeApi}. The API key is only ever sent as a header, never logged.
 */
public class CurseForgeClient implements CurseForgeApi {

    private static final String BASE = "https://api.curseforge.com";
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final String apiKey;

    public CurseForgeClient(String apiKey) {
        this.apiKey = apiKey;
    }

    @Override
    public JsonNode getFiles(List<Long> fileIds) throws IOException {
        return post("/v1/mods/files", Collections.singletonMap("fileIds", fileIds));
    }

    @Override
    public JsonNode getMods(List<Long> modIds) throws IOException {
        return post("/v1/mods", Collections.singletonMap("modIds", modIds));
    }

    @Override
    public JsonNode searchModpacks(String searchFilter) throws IOException {
        String query = URLEncoder.encode(searchFilter, "UTF-8");
        return get("/v1/mods/search?gameId=432&classId=4471&pageSize=20&searchFilter=" + query);
    }

    @Override
    public JsonNode getModFiles(long modId, int index, int pageSize) throws IOException {
        return get("/v1/mods/" + modId + "/files?pageSize=" + pageSize + "&index=" + index);
    }

    @Override
    public JsonNode getFile(long modId, long fileId) throws IOException {
        return get("/v1/mods/" + modId + "/files/" + fileId);
    }

    private JsonNode post(String path, Object body) throws IOException {
        JsonNode data = send(HttpRequest.post(HttpRequest.url(BASE + path)), path, body);
        if (!data.isArray()) {
            throw new IOException("Unexpected response from CurseForge for " + path);
        }
        return data;
    }

    private JsonNode get(String path) throws IOException {
        return send(HttpRequest.get(HttpRequest.url(BASE + path)), path, null);
    }

    private JsonNode send(HttpRequest request, String path, Object body) throws IOException {
        try (HttpRequest r = request) {
            r.header("x-api-key", apiKey).header("Accept", "application/json");
            if (body != null) {
                r.bodyJson(body);
            }
            r.execute();
            int code = r.getResponseCode();
            if (code == 401 || code == 403) {
                throw new IOException("CurseForge rejected the API key (HTTP " + code + ").");
            }
            r.expectResponseCode(200);
            JsonNode data = MAPPER.readTree(r.returnContent().asString("UTF-8")).get("data");
            if (data == null) {
                throw new IOException("Unexpected response from CurseForge for " + path);
            }
            return data;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while contacting CurseForge", e);
        }
    }
}
