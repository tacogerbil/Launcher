package com.skcraft.launcher.creator.branding;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class NewsFilesTest {

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private static String read(File f) throws Exception {
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }

    private static void write(File f, String text) throws Exception {
        Files.write(f.toPath(), text.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    public void freshFolderGetsStarterMarkdownAndGeneratedHtml() throws Exception {
        File dir = tmp.newFolder();
        NewsFiles.write(dir, "Pack", new ArrayList<String>());
        String md = read(new File(dir, "news.md"));
        assertEquals(2, md.split("(?m)^## ", -1).length - 1);
        assertTrue(md.contains("Edit news.md in the _upload folder"));
        assertTrue(read(new File(dir, "news.html")).contains("<h2>Welcome to Pack</h2>"));
    }

    @Test
    public void existingMarkdownIsNeverOverwrittenAndHtmlIsRegeneratedFromIt() throws Exception {
        File dir = tmp.newFolder();
        write(new File(dir, "news.md"), "## Mine\n\ntext\n");
        write(new File(dir, "news.html"), "old");
        List<String> log = new ArrayList<>();
        NewsFiles.write(dir, "Pack", log);
        assertEquals("## Mine\n\ntext\n", read(new File(dir, "news.md")));
        assertTrue(read(new File(dir, "news.html")).contains("<h2>Mine</h2>"));
        assertTrue(log.get(0).startsWith("Kept existing"));
    }

    @Test
    public void handWrittenHtmlWithNoMarkdownIsKeptOnceAndBackedUp() throws Exception {
        File dir = tmp.newFolder();
        write(new File(dir, "news.html"), "<p>hand written</p>");
        NewsFiles.write(dir, "Pack", new ArrayList<String>());
        assertEquals("<p>hand written</p>", read(new File(dir, "news.html")));
        assertEquals("<p>hand written</p>", read(new File(dir, "news.html.bak")));
        assertTrue(new File(dir, "news.md").exists());
        NewsFiles.write(dir, "Pack", new ArrayList<String>());
        assertFalse(read(new File(dir, "news.html")).contains("hand written"));
        assertEquals("<p>hand written</p>", read(new File(dir, "news.html.bak")));
    }
}
