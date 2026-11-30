package com.skcraft.launcher.fancy;

import com.skcraft.launcher.fancy.news.NewsFetcher;
import com.skcraft.launcher.fancy.news.NewsItem;
import lombok.extern.java.Log;

import javax.swing.SwingUtilities;
import java.net.URL;
import java.util.List;
import java.util.function.Consumer;
import java.util.logging.Level;

/** Downloads news.md on a background thread and hands the result back on the Swing thread. */
@Log
final class NewsLoader {

    private NewsLoader() {
    }

    /**
     * Starts the download.
     *
     * @param url the news.md address
     * @param onItems called on the Swing thread with the parsed items
     * @param onFailure called on the Swing thread if the file could not be fetched or holds no news
     */
    static void load(final URL url, final Consumer<List<NewsItem>> onItems, final Runnable onFailure) {
        Thread thread = new Thread(() -> {
            try {
                List<NewsItem> items = NewsFetcher.fetch(url);
                SwingUtilities.invokeLater(() -> onItems.accept(items));
            } catch (Exception e) {
                log.log(Level.WARNING, "Could not load Markdown news from " + url + ", using the web page instead", e);
                SwingUtilities.invokeLater(onFailure);
            }
        }, "news-markdown-loader");
        thread.setDaemon(true);
        thread.start();
    }
}
