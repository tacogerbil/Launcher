package com.skcraft.launcher.creator.importer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.Assert.*;

public class CurseForgeResolverTest {

    private static final ObjectMapper M = new ObjectMapper();

    private static final String FILES = "[" +
            "{\"id\":6383884,\"modId\":257814,\"fileName\":\"Core.jar\",\"downloadUrl\":\"https://edge.forgecdn.net/files/Core.jar\"," +
            "\"hashes\":[{\"value\":\"md5md5\",\"algo\":2},{\"value\":\"sha1sha1\",\"algo\":1}]}," +
            "{\"id\":200,\"modId\":100,\"fileName\":\"Pack.zip\",\"downloadUrl\":\"https://edge.forgecdn.net/files/Pack.zip\",\"hashes\":[]}," +
            "{\"id\":201,\"modId\":101,\"fileName\":\"Blocked.jar\",\"downloadUrl\":null,\"hashes\":[]}," +
            "{\"id\":202,\"modId\":102,\"fileName\":\"Rescued.jar\",\"downloadUrl\":null,\"hashes\":[{\"value\":\"RESCUE\",\"algo\":1}]}]";
    private static final String MODS = "[" +
            "{\"id\":257814,\"classId\":6,\"links\":{\"websiteUrl\":\"https://cf/core\"}}," +
            "{\"id\":100,\"classId\":12,\"links\":{\"websiteUrl\":\"https://cf/pack\"}}," +
            "{\"id\":102,\"classId\":6,\"links\":{\"websiteUrl\":\"https://cf/rescued\"}}," +
            "{\"id\":101,\"classId\":6,\"links\":{\"websiteUrl\":\"https://cf/blocked\"}}]";

    private static class FakeApi implements CurseForgeApi {
        @Override
        public JsonNode getFiles(List<Long> ids) throws IOException {
            return M.readTree(FILES);
        }

        @Override
        public JsonNode getMods(List<Long> ids) throws IOException {
            return M.readTree(MODS);
        }

        @Override
        public JsonNode searchModpacks(String filter) {
            throw new UnsupportedOperationException();
        }

        @Override
        public JsonNode getModFiles(long modId, int index, int pageSize) {
            throw new UnsupportedOperationException();
        }

        @Override
        public JsonNode getFile(long modId, long fileId) {
            throw new UnsupportedOperationException();
        }
    }

    @Test
    public void splitsDownloadsAndManual() throws Exception {
        ImportPlan plan = ManifestParser.parse(ManifestParserTest.resource("curseforge-manifest.json"));
        new CurseForgeResolver(new FakeApi(), h -> java.util.Collections.singletonMap("rescue", "https://cdn.modrinth.com/r.jar")).resolve(plan);

        assertEquals(3, plan.getDownloads().size());
        assertEquals("Modrinth", plan.getDownloads().get(2).getSource());
        assertEquals("https://cdn.modrinth.com/r.jar", plan.getDownloads().get(2).getUrl());
        assertEquals("mods/Core.jar", plan.getDownloads().get(0).getPath());
        assertEquals("sha1sha1", plan.getDownloads().get(0).getSha1());
        assertEquals("resourcepacks/Pack.zip", plan.getDownloads().get(1).getPath());
        assertFalse(plan.getDownloads().get(1).isRequired());

        assertEquals(1, plan.getManual().size());
        assertEquals("CurseForge", plan.getDownloads().get(0).getSource());
        assertEquals("mods/Blocked.jar", plan.getManual().get(0).getPath());
        assertEquals("https://cf/blocked", plan.getManual().get(0).getPageUrl());
        assertTrue(plan.getManual().get(0).getNote().contains("no Modrinth copy"));
        assertEquals(plan.getManifestFileCount(), plan.getDownloads().size() + plan.getManual().size());
        assertTrue(ImportReport.build(plan, 5).contains("save as: src/mods/Blocked.jar"));
    }
}
