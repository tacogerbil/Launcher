package com.skcraft.launcher.fancy;

import com.skcraft.launcher.Instance;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import javax.imageio.ImageIO;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class CardImageCacheTest {

    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private final BufferedImage background = new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB);
    private final AtomicInteger changes = new AtomicInteger();

    private static byte[] png(int w, int h) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB), "png", out);
        return out.toByteArray();
    }

    private CardImageCache cache(CardFetcher fetcher) {
        return new CardImageCache(CardArt.constant(background), fetcher, Runnable::run, changes::incrementAndGet);
    }

    private Instance instance(boolean local, String url) throws Exception {
        Instance i = new Instance();
        i.setName("pack");
        i.setLocal(local);
        i.setDir(tmp.newFolder());
        if (url != null) {
            i.setCardImageURL(new URL(url));
        }
        return i;
    }

    @Test
    public void downloadedCardWinsAndIsCached() throws Exception {
        byte[] data = png(30, 20);
        Instance i = instance(true, "http://x/cards/pack.png");
        Image image = cache(u -> data).imageFor(i);
        assertEquals(30, image.getWidth(null));
        assertTrue(new File(i.getDir(), "card.png").isFile());
        assertEquals(1, changes.get());
    }

    @Test
    public void noUrlAndNoCacheFallsBackToBackground() throws Exception {
        Instance i = instance(true, null);
        assertSame(background, cache(u -> png(5, 5)).imageFor(i));
    }

    @Test
    public void notFoundFallsBackToBackground() throws Exception {
        Instance i = instance(true, "http://x/cards/pack.png");
        assertSame(background, cache(u -> null).imageFor(i));
    }

    @Test
    public void cachedCopyIsUsedWhenDownloadFails() throws Exception {
        Instance i = instance(true, "http://x/cards/pack.png");
        Files.write(new File(i.getDir(), "card.png").toPath(), png(12, 12));
        Image image = cache(u -> { throw new IOException("offline"); }).imageFor(i);
        assertEquals(12, image.getWidth(null));
    }

    @Test
    public void notFoundRemovesStaleCache() throws Exception {
        Instance i = instance(true, "http://x/cards/pack.png");
        File file = new File(i.getDir(), "card.png");
        Files.write(file.toPath(), png(12, 12));
        assertSame(background, cache(u -> null).imageFor(i));
        assertFalse(file.exists());
    }

    @Test
    public void undecodableDownloadIsIgnored() throws Exception {
        Instance i = instance(true, "http://x/cards/pack.png");
        assertSame(background, cache(u -> new byte[] {1, 2, 3}).imageFor(i));
        assertFalse(new File(i.getDir(), "card.png").exists());
    }

    @Test
    public void uninstalledPackIsKeptInMemoryOnly() throws Exception {
        Instance i = instance(false, "http://x/cards/pack.png");
        Image image = cache(u -> png(9, 9)).imageFor(i);
        assertNotSame(background, image);
        assertNotNull(image);
        assertFalse(new File(i.getDir(), "card.png").exists());
    }

    @Test
    public void loadsOncePerAddress() throws Exception {
        final AtomicInteger calls = new AtomicInteger();
        CardImageCache cache = cache(u -> { calls.incrementAndGet(); return png(5, 5); });
        Instance i = instance(true, "http://x/cards/pack.png");
        cache.imageFor(i);
        cache.imageFor(i);
        assertEquals(1, calls.get());
    }
}
