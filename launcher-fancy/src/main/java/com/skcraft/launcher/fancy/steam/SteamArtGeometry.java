package com.skcraft.launcher.fancy.steam;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.List;

/**
 * Pure Java2D geometry and composition for Steam library grid artwork:
 * hero (1920x620), wide (920x430), portrait (600x900 with centered icon), logo, and icon.
 */
public final class SteamArtGeometry {

    public static final int HERO_WIDTH = 1920;
    public static final int HERO_HEIGHT = 620;
    public static final int WIDE_WIDTH = 920;
    public static final int WIDE_HEIGHT = 430;
    public static final int PORTRAIT_WIDTH = 600;
    public static final int PORTRAIT_HEIGHT = 900;

    private static final double PORTRAIT_ICON_FRACTION = 0.50;

    private SteamArtGeometry() {
    }

    /** Returns the 5 grid art filenames under {@code userdata/<id>/config/grid/} for an unsigned appid. */
    public static List<String> gridFileNames(String unsignedAppId) {
        return Arrays.asList(
                unsignedAppId + "_icon.png",
                unsignedAppId + "_logo.png",
                unsignedAppId + "_hero.png",
                unsignedAppId + ".png",
                unsignedAppId + "p.png");
    }

    /**
     * Computes the centered source crop rectangle that fills {@code dstW x dstH} without stretching.
     *
     * @throws IllegalArgumentException if any dimension is non-positive
     */
    public static Rectangle coverCropRect(int srcW, int srcH, int dstW, int dstH) {
        if (srcW <= 0 || srcH <= 0 || dstW <= 0 || dstH <= 0) {
            throw new IllegalArgumentException("Image dimensions must be positive");
        }
        double srcRatio = (double) srcW / srcH;
        double dstRatio = (double) dstW / dstH;
        int cropW;
        int cropH;
        if (srcRatio > dstRatio) {
            cropH = srcH;
            cropW = Math.max(1, (int) Math.round(srcH * dstRatio));
        } else {
            cropW = srcW;
            cropH = Math.max(1, (int) Math.round(srcW / dstRatio));
        }
        int x = Math.max(0, (srcW - cropW) / 2);
        int y = Math.max(0, (srcH - cropH) / 2);
        return new Rectangle(x, y, Math.min(cropW, srcW - x), Math.min(cropH, srcH - y));
    }

    /**
     * Computes a centered destination rectangle for an icon inside {@code dstW x dstH},
     * fitting within {@code maxFraction} of the smaller target dimension while preserving aspect ratio.
     */
    public static Rectangle centeredIconRect(int iconW, int iconH, int dstW, int dstH, double maxFraction) {
        if (iconW <= 0 || iconH <= 0 || dstW <= 0 || dstH <= 0 || maxFraction <= 0) {
            throw new IllegalArgumentException("Dimensions and maxFraction must be positive");
        }
        double maxSide = Math.min(dstW, dstH) * maxFraction;
        double scale = Math.min(maxSide / iconW, maxSide / iconH);
        int w = Math.max(1, (int) Math.round(iconW * scale));
        int h = Math.max(1, (int) Math.round(iconH * scale));
        return new Rectangle((dstW - w) / 2, (dstH - h) / 2, w, h);
    }

    /** Renders {@code background} cover-cropped to {@code dstW x dstH}. */
    public static BufferedImage renderCover(BufferedImage background, int dstW, int dstH) {
        Rectangle crop = coverCropRect(background.getWidth(), background.getHeight(), dstW, dstH);
        BufferedImage out = new BufferedImage(dstW, dstH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = highQualityGraphics(out);
        g.drawImage(background, 0, 0, dstW, dstH,
                crop.x, crop.y, crop.x + crop.width, crop.y + crop.height, null);
        g.dispose();
        return out;
    }

    /** Renders the portrait capsule (600x900): cover-cropped background with the icon centered on top. */
    public static BufferedImage renderPortrait(BufferedImage background, BufferedImage icon) {
        BufferedImage out = renderCover(background, PORTRAIT_WIDTH, PORTRAIT_HEIGHT);
        if (icon != null) {
            Rectangle target = centeredIconRect(icon.getWidth(), icon.getHeight(),
                    PORTRAIT_WIDTH, PORTRAIT_HEIGHT, PORTRAIT_ICON_FRACTION);
            Graphics2D g = highQualityGraphics(out);
            g.drawImage(icon, target.x, target.y, target.width, target.height, null);
            g.dispose();
        }
        return out;
    }

    private static Graphics2D highQualityGraphics(BufferedImage image) {
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        return g;
    }
}
