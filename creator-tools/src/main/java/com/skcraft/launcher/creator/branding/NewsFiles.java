package com.skcraft.launcher.creator.branding;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;

/**
 * Writes the news files into the upload folder: a starter news.md if missing (never overwritten), and news.html
 * generated from it so Classic and older launchers still show the news. Without a news.md, news.html is written
 * only if missing, as before.
 */
final class NewsFiles {

    private NewsFiles() {
    }

    /** Writes the news files and appends what it did to {@code log}. */
    static void write(File uploadDir, String displayName, List<String> log) throws IOException {
        File markdown = new File(uploadDir, "news.md");
        File html = new File(uploadDir, "news.html");
        boolean createdMarkdown = false;
        if (!markdown.exists()) {
            Files.write(markdown.toPath(), StarterFiles.newsMarkdown(displayName).getBytes(StandardCharsets.UTF_8));
            createdMarkdown = true;
            log.add("Wrote " + markdown + " (starter news)");
        } else {
            log.add("Kept existing " + markdown);
        }
        if (createdMarkdown && html.exists()) {
            // An existing hand-written news.html is left alone this once; it is replaced from news.md on the next build.
            log.add("Kept existing " + html + " (it will be generated from news.md on the next build; "
                    + "a copy is saved as news.html.bak)");
            backupOnce(html);
            return;
        }
        String text = new String(Files.readAllBytes(markdown.toPath()), StandardCharsets.UTF_8);
        Files.write(html.toPath(), NewsPage.fromMarkdown(text, displayName).getBytes(StandardCharsets.UTF_8));
        log.add("Wrote " + html + " (from news.md)");
    }

    private static void backupOnce(File html) throws IOException {
        File backup = new File(html.getParentFile(), "news.html.bak");
        if (!backup.exists()) {
            Files.copy(html.toPath(), backup.toPath());
        }
    }
}
