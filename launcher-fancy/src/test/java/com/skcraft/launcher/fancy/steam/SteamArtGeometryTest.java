package com.skcraft.launcher.fancy.steam;

import org.junit.Test;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class SteamArtGeometryTest {

    @Test
    public void coverCropCentersWiderAndTallerSourcesWithoutDistortion() {
        Rectangle fromWide = SteamArtGeometry.coverCropRect(1920, 1080, 600, 900);
        assertEquals(1080, fromWide.height);
        assertEquals(720, fromWide.width);
        assertEquals(600, fromWide.x);
        assertEquals(0, fromWide.y);

        Rectangle fromTall = SteamArtGeometry.coverCropRect(1000, 1000, 1920, 620);
        assertEquals(1000, fromTall.width);
        assertEquals(323, fromTall.height);
        assertEquals(0, fromTall.x);
        assertEquals(338, fromTall.y);
    }

    @Test
    public void centeredIconRectFitsInsidePortraitAndPreservesAspect() {
        Rectangle rect = SteamArtGeometry.centeredIconRect(256, 128, 600, 900, 0.5);
        assertEquals(300, rect.width);
        assertEquals(150, rect.height);
        assertEquals(150, rect.x);
        assertEquals(375, rect.y);
    }

    @Test
    public void rendersHeroWideAndPortraitAtExactSteamDimensions() {
        BufferedImage bg = solidImage(1280, 720, Color.BLUE);
        BufferedImage icon = solidImage(128, 128, Color.RED);

        BufferedImage hero = SteamArtGeometry.renderCover(bg, SteamArtGeometry.HERO_WIDTH, SteamArtGeometry.HERO_HEIGHT);
        assertEquals(1920, hero.getWidth());
        assertEquals(620, hero.getHeight());

        BufferedImage wide = SteamArtGeometry.renderCover(bg, SteamArtGeometry.WIDE_WIDTH, SteamArtGeometry.WIDE_HEIGHT);
        assertEquals(920, wide.getWidth());
        assertEquals(430, wide.getHeight());

        BufferedImage portrait = SteamArtGeometry.renderPortrait(bg, icon);
        assertEquals(600, portrait.getWidth());
        assertEquals(900, portrait.getHeight());
        assertEquals(Color.RED.getRGB(), portrait.getRGB(300, 450));
        assertEquals(Color.BLUE.getRGB(), portrait.getRGB(5, 5));
    }

    @Test
    public void generatesExpectedGridFileNames() {
        List<String> names = SteamArtGeometry.gridFileNames("2147483648");
        assertEquals(5, names.size());
        assertTrue(names.contains("2147483648_icon.png"));
        assertTrue(names.contains("2147483648_logo.png"));
        assertTrue(names.contains("2147483648_hero.png"));
        assertTrue(names.contains("2147483648.png"));
        assertTrue(names.contains("2147483648p.png"));
    }

    private static BufferedImage solidImage(int w, int h, Color color) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, w, h);
        g.dispose();
        return img;
    }
}
