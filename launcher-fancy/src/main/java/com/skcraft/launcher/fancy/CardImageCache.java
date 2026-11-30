package com.skcraft.launcher.fancy;

import com.skcraft.launcher.Instance;
import lombok.extern.java.Log;

import javax.imageio.ImageIO;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.logging.Level;

/**
 * Per-pack card pictures. {@link #imageFor} answers at once: the pack's own picture if one has arrived, otherwise
 * the fallback (the launcher background). The first time a pack is asked about, the loading is queued on the
 * executor: the copy cached in the instance folder ({@code card.png}) is shown first, then the picture is
 * downloaded again and the cache refreshed. Nothing here runs on the Swing thread except {@link #imageFor}.
 */
@Log
final class CardImageCache implements CardArt {

    static final String CACHE_NAME = "card.png";

    private final CardArt fallback;
    private final CardFetcher fetcher;
    private final Executor executor;
    private final Runnable onChange;
    private final Map<String, Entry> entries = new ConcurrentHashMap<>();

    /**
     * @param fallback used while a pack has no picture of its own
     * @param fetcher downloads pictures
     * @param executor runs the loading off the Swing thread
     * @param onChange called (from the loading thread) when a picture arrives or goes away
     */
    CardImageCache(CardArt fallback, CardFetcher fetcher, Executor executor, Runnable onChange) {
        this.fallback = fallback;
        this.fetcher = fetcher;
        this.executor = executor;
        this.onChange = onChange;
    }

    @Override
    public Image imageFor(Instance instance) {
        String name = instance.getName();
        if (name == null) {
            return fallback.imageFor(instance);
        }
        URL url = instance.getCardImageURL();
        Entry entry = entries.get(name);
        if (entry == null || !sameUrl(entry.url, url)) {
            Entry fresh = new Entry(url, entry == null ? null : entry.image);
            entries.put(name, fresh);
            entry = fresh;
            final Entry toLoad = fresh;
            final File cache = cacheFile(instance);
            executor.execute(() -> load(toLoad, url, cache));
        }
        Image own = entry.image;
        return own != null ? own : fallback.imageFor(instance);
    }

    /** Only installed packs have a folder; asking an uninstalled pack for its folder would create one. */
    private static File cacheFile(Instance instance) {
        return instance.isLocal() ? new File(instance.getDir(), CACHE_NAME) : null;
    }

    private static boolean sameUrl(URL a, URL b) {
        return a == null ? b == null : b != null && a.toExternalForm().equals(b.toExternalForm());
    }

    private void load(Entry entry, URL url, File cache) {
        if (cache != null && cache.isFile()) {
            show(entry, readFile(cache));
        }
        if (url == null) {
            return;
        }
        try {
            byte[] bytes = fetcher.fetch(url);
            if (bytes == null) {
                dropCard(entry, cache);
                return;
            }
            BufferedImage image = decode(bytes);
            if (image == null) {
                log.fine("Card image from " + url + " is not a readable picture");
                return;
            }
            show(entry, image);
            writeCache(cache, bytes);
        } catch (IOException | RuntimeException e) {
            log.log(Level.FINE, "Could not download card image " + url, e);
        }
    }

    private void show(Entry entry, BufferedImage image) {
        if (image != null) {
            entry.image = image;
            onChange.run();
        }
    }

    /** The server has no card: forget the picture and the stale cached copy. */
    private void dropCard(Entry entry, File cache) {
        boolean had = entry.image != null;
        entry.image = null;
        if (cache != null) {
            cache.delete();
        }
        if (had) {
            onChange.run();
        }
    }

    private static BufferedImage readFile(File file) {
        try {
            return ImageIO.read(file);
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    static BufferedImage decode(byte[] bytes) throws IOException {
        return ImageIO.read(new ByteArrayInputStream(bytes));
    }

    private static void writeCache(File cache, byte[] bytes) {
        if (cache == null || !cache.getParentFile().isDirectory()) {
            return;
        }
        File temp = new File(cache.getParentFile(), CACHE_NAME + ".tmp");
        try {
            Files.write(temp.toPath(), bytes);
            Files.move(temp.toPath(), cache.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            log.log(Level.FINE, "Could not cache card image", e);
            temp.delete();
        }
    }

    private static final class Entry {
        final URL url;
        volatile BufferedImage image;

        Entry(URL url, BufferedImage image) {
            this.url = url;
            this.image = image;
        }
    }
}
