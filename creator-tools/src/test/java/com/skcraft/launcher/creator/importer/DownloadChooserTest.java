package com.skcraft.launcher.creator.importer;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.Test;

import java.util.Collections;
import java.util.Map;

import static org.junit.Assert.*;

public class DownloadChooserTest {

    private final Map<String, String> mr = Collections.singletonMap("abc", "https://cdn.modrinth.com/x.jar");

    @Test
    public void curseForgeUrlWins() {
        DownloadChooser.Choice c = DownloadChooser.pick("https://cf/x.jar", "abc", mr);
        assertEquals(DownloadChooser.Source.CURSEFORGE, c.source);
        assertEquals("https://cf/x.jar", c.url);
    }

    @Test
    public void modrinthMatchWhenBlocked() {
        DownloadChooser.Choice c = DownloadChooser.pick(null, "ABC", mr);
        assertEquals(DownloadChooser.Source.MODRINTH, c.source);
        assertEquals("https://cdn.modrinth.com/x.jar", c.url);
    }

    @Test
    public void manualOtherwise() {
        assertEquals(DownloadChooser.Source.MANUAL, DownloadChooser.pick(null, "zzz", mr).source);
        assertEquals(DownloadChooser.Source.MANUAL, DownloadChooser.pick(null, null, mr).source);
        assertEquals(DownloadChooser.Source.MANUAL, DownloadChooser.pick(null, "abc", null).source);
    }

    @Test
    public void parsesModrinthResponse() throws Exception {
        String json = "{\"abc\":{\"files\":[{\"url\":\"https://cdn.modrinth.com/x.jar\",\"hashes\":{\"sha1\":\"abc\",\"sha512\":\"d\"}}]}}";
        assertEquals("https://cdn.modrinth.com/x.jar", ModrinthLookup.parse(new ObjectMapper().readTree(json)).get("abc"));
    }
}
