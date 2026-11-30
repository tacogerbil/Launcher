package com.skcraft.launcher.creator.importer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.Assert.*;

public class ServerPackFinderTest {

    private static final ObjectMapper M = new ObjectMapper();
    private static final String SHA = "F1158772CB8608370377148D00E40A0D45B5DF88";

    private static String file(long id, String sha, long len, long serverId) {
        return "{\"id\":" + id + ",\"fileLength\":" + len + ",\"serverPackFileId\":" + serverId
                + ",\"hashes\":[{\"value\":\"" + sha + "\",\"algo\":1}]}";
    }

    private static class FakeApi implements CurseForgeApi {
        String search = "[]";
        /** Queries containing this word return no results (like CurseForge's all-words search). */
        String blockWord = "";
        java.util.List<String> queries = new java.util.ArrayList<>();
        String pageFiles = "[]";
        String serverFile = "{\"fileName\":\"Server.zip\",\"fileLength\":605,\"downloadUrl\":\"https://cdn/Server.zip\","
                + "\"hashes\":[{\"value\":\"AA\",\"algo\":1}]}";
        boolean fail;
        int pageCalls;

        @Override
        public JsonNode searchModpacks(String f) throws IOException {
            if (fail) {
                throw new IOException("HTTP 500");
            }
            queries.add(f);
            return M.readTree(!blockWord.isEmpty() && f.contains(blockWord) ? "[]" : search);
        }

        @Override
        public JsonNode getModFiles(long modId, int index, int pageSize) throws IOException {
            pageCalls++;
            return M.readTree(pageFiles);
        }

        @Override
        public JsonNode getFile(long modId, long fileId) throws IOException {
            return M.readTree(serverFile);
        }

        @Override
        public JsonNode getFiles(List<Long> ids) {
            throw new UnsupportedOperationException();
        }

        @Override
        public JsonNode getMods(List<Long> ids) {
            throw new UnsupportedOperationException();
        }
    }

    private static String named(long id, String name, String latestFiles) {
        return "{\"id\":" + id + ",\"name\":\"" + name + "\",\"authors\":[{\"name\":\"Ann\"},{\"name\":\"Bob\"}],"
                + "\"links\":{\"websiteUrl\":\"https://cf/p" + id + "\"},\"latestFiles\":[" + latestFiles + "]}";
    }

    private static String mod(long id, String latestFiles) {
        return "{\"id\":" + id + ",\"links\":{\"websiteUrl\":\"https://cf/p" + id + "\"},\"latestFiles\":[" + latestFiles + "]}";
    }

    @Test
    public void matchesBySha1AndRejectsLookalike() {
        FakeApi api = new FakeApi();
        api.search = "[" + mod(1, file(10, "other", 5, 99)) + "," + mod(2, file(20, SHA, 5, 77)) + "]";
        ServerPackFinder.Result r = new ServerPackFinder(api).find("Pack", SHA.toLowerCase(), 5);
        assertNotNull(r.getMessage(), r.getPack());
        assertEquals(2, r.getPack().getModId());
        assertEquals(77, r.getPack().getFileId());
        assertEquals("Server.zip", r.getPack().getFileName());
        assertEquals("aa", r.getPack().getSha1());
        assertEquals("https://cf/p2/files/77", r.getPack().getPageUrl());
        assertEquals("lookalike mod paged once, match mod not", 1, api.pageCalls);
    }

    @Test
    public void lengthMismatchRejected() {
        FakeApi api = new FakeApi();
        api.search = "[" + mod(2, file(20, SHA, 5, 77)) + "]";
        assertNull(new ServerPackFinder(api).find("Pack", SHA, 6).getPack());
    }

    @Test
    public void searchesFilePagesWhenNotInLatest() {
        FakeApi api = new FakeApi();
        api.search = "[" + mod(3, "") + "]";
        api.pageFiles = "[" + file(30, SHA, 5, 78) + "]";
        ServerPackFinder.Result r = new ServerPackFinder(api).find("Pack", SHA, 5);
        assertEquals(78, r.getPack().getFileId());
        assertEquals(1, api.pageCalls);
    }

    @Test
    public void noServerPackFileId() {
        FakeApi api = new FakeApi();
        api.search = "[" + mod(2, file(20, SHA, 5, 0)) + "]";
        ServerPackFinder.Result r = new ServerPackFinder(api).find("Pack", SHA, 5);
        assertNull(r.getPack());
        assertFalse(r.isFailed());
        assertTrue(ServerPackOutcome.fromLookup(r).render().startsWith("none published"));
    }

    @Test
    public void nullDownloadUrlGivesManualLink() {
        FakeApi api = new FakeApi();
        api.search = "[" + mod(2, file(20, SHA, 5, 77)) + "]";
        api.serverFile = "{\"fileName\":\"S.zip\",\"downloadUrl\":null,\"hashes\":[]}";
        ServerPackFinder.Result r = new ServerPackFinder(api).find("Pack", SHA, 5);
        assertNull(r.getPack().getDownloadUrl());
        assertNull(r.getPack().getSha1());
        assertTrue(ServerPackOutcome.fromLookup(r).render().contains("https://cf/p2/files/77"));
    }

    @Test
    public void noMatchAtAll() {
        FakeApi api = new FakeApi();
        api.search = "[" + mod(1, file(10, "other", 5, 99)) + "]";
        ServerPackFinder.Result r = new ServerPackFinder(api).find("Pack", SHA, 5);
        assertNull(r.getPack());
        assertFalse(r.isFailed());
    }

    @Test
    public void searchErrorIsReportedNotThrown() {
        FakeApi api = new FakeApi();
        api.fail = true;
        ServerPackFinder.Result r = new ServerPackFinder(api).find("Pack", SHA, 5);
        assertTrue(r.isFailed());
        assertEquals("lookup failed: HTTP 500\n", ServerPackOutcome.fromLookup(r).render());
    }

    @Test
    public void dropsTrailingWordsUntilSearchFindsIt() {
        FakeApi api = new FakeApi();
        api.search = "[" + mod(2, file(20, SHA, 5, 77)) + "]";
        api.blockWord = "Beta";
        ServerPackFinder.Result r = new ServerPackFinder(api).find("Deceased_Beta_DH_Edition", SHA, 5);
        assertNotNull(r.getPack());
        assertEquals("Deceased_Beta_DH_Edition", api.queries.get(0));
        assertEquals("Deceased", api.queries.get(api.queries.size() - 1));
    }

    @Test
    public void twoMatchingProjectsWithoutExactNameAreAmbiguous() {
        FakeApi api = new FakeApi();
        api.search = "[" + named(1, "Other Pack", file(10, SHA, 5, 71)) + "," + named(2, "Another Pack", file(20, SHA, 5, 72)) + "]";
        ServerPackFinder.Result r = new ServerPackFinder(api).find("Deceased Craft", SHA, 5);
        assertNull(r.getPack());
        assertTrue(r.isAmbiguous());
        assertFalse(r.isFailed());
        assertTrue(r.getMessage(), r.getMessage().contains("Other Pack (id 1)") && r.getMessage().contains("Another Pack (id 2)"));
        assertTrue(ServerPackOutcome.fromLookup(r).render().startsWith("no server pack chosen, ambiguous"));
    }

    @Test
    public void twoExactNameMatchesAreAmbiguous() {
        FakeApi api = new FakeApi();
        api.search = "[" + named(1, "Deceased Craft", file(10, SHA, 5, 71)) + "," + named(2, "Deceased-Craft", file(20, SHA, 5, 72)) + "]";
        assertTrue(new ServerPackFinder(api).find("deceased_craft", SHA, 5).isAmbiguous());
    }

    @Test
    public void exactNameMatchWinsAmongTwo() {
        FakeApi api = new FakeApi();
        api.search = "[" + named(1, "Knockoff", file(10, SHA, 5, 71)) + "," + named(2, "Deceased Craft!", file(20, SHA, 5, 72)) + "]";
        ServerPackFinder.Result r = new ServerPackFinder(api).find("Deceased_Craft", SHA, 5);
        assertNotNull(r.getMessage(), r.getPack());
        assertEquals(2, r.getPack().getModId());
        assertEquals("Deceased Craft!", r.getPack().getProjectName());
        assertEquals("Ann, Bob", r.getPack().getAuthors());
        assertEquals("https://cf/p2", r.getPack().getWebsiteUrl());
        assertTrue(ServerPackOutcome.fromLookup(r).render()
                .contains("Official server pack from Deceased Craft! by Ann, Bob - https://cf/p2"));
    }

    @Test
    public void singleMatchIsAcceptedWhateverItsName() {
        FakeApi api = new FakeApi();
        api.search = "[" + named(1, "Unrelated", file(10, "other", 5, 71)) + "," + named(2, "Renamed Pack", file(20, SHA, 5, 72)) + "]";
        ServerPackFinder.Result r = new ServerPackFinder(api).find("Deceased_Craft", SHA, 5);
        assertEquals(2, r.getPack().getModId());
    }
}
