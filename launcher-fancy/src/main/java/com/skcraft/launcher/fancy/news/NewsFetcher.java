package com.skcraft.launcher.fancy.news;

import com.skcraft.launcher.util.HttpRequest;

import java.io.IOException;
import java.net.URL;
import java.util.List;

/** I/O adapter: downloads {@code news.md} and parses it. Call it off the Swing thread. */
public final class NewsFetcher {

    private NewsFetcher() {
    }

    /**
     * Downloads and parses the Markdown news.
     *
     * @param url where news.md lives
     * @return the items, never empty
     * @throws IOException if the download fails or the file holds no news items
     * @throws InterruptedException if interrupted while reading
     */
    public static List<NewsItem> fetch(URL url) throws IOException, InterruptedException {
        String text = HttpRequest.get(url).execute().expectResponseCode(200)
                .returnContent().asString("UTF-8");
        List<NewsItem> items = NewsParser.parse(text);
        if (items.isEmpty()) {
            throw new IOException("No news items (## headings) found in " + url);
        }
        return items;
    }
}
