package com.skcraft.launcher.fancy;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Rectangle;
import java.awt.color.ColorSpace;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.ColorConvertOp;
import java.util.IdentityHashMap;
import java.util.Map;

/** Paints one pack card: rounded picture (greyscale if not installed), title, status line, and a glow if selected. */
final class CardPainter {

    private static final Color INSTALLED = new Color(120, 220, 140);
    private static final Color UPDATE = new Color(255, 200, 90);
    private static final Color MISSING = new Color(190, 195, 205);

    private final Map<Image, Image> greyCache = new IdentityHashMap<>();

    /** Draws the card inside {@code r}. */
    void paint(Graphics2D g, Rectangle r, String title, CardStatus status, Image art, boolean selected) {
        Graphics2D g2 = (Graphics2D) g.create();
        int arc = Math.max(12, r.height / 9);
        if (selected) {
            paintGlow(g2, r, arc);
        }
        g2.setClip(new RoundRectangle2D.Double(r.x, r.y, r.width, r.height, arc, arc));
        paintPicture(g2, r, status.isGreyscale() ? grey(art) : art);
        paintShade(g2, r, selected);
        paintText(g2, r, title, status);
        g2.setClip(null);
        g2.setStroke(new BasicStroke(selected ? 2.5f : 1.5f));
        g2.setColor(selected ? new Color(215, 235, 255) : new Color(255, 255, 255, 80));
        g2.drawRoundRect(r.x, r.y, r.width - 1, r.height - 1, arc, arc);
        g2.dispose();
    }

    private void paintGlow(Graphics2D g, Rectangle r, int arc) {
        for (int i = 10; i >= 1; i--) {
            float alpha = 0.05f + 0.012f * (10 - i);
            g.setColor(new Color(150, 205, 255, Math.min(255, (int) (alpha * 255))));
            g.setStroke(new BasicStroke(i * 1.6f));
            g.drawRoundRect(r.x, r.y, r.width - 1, r.height - 1, arc + i, arc + i);
        }
    }

    private void paintPicture(Graphics2D g, Rectangle r, Image art) {
        if (art == null || art.getWidth(null) <= 0) {
            g.setPaint(new GradientPaint(0, r.y, new Color(40, 48, 66), 0, r.y + r.height, new Color(14, 18, 28)));
            g.fillRect(r.x, r.y, r.width, r.height);
            return;
        }
        int iw = art.getWidth(null);
        int ih = art.getHeight(null);
        double target = r.width / (double) r.height;
        int sw = iw;
        int sh = ih;
        if (iw / (double) ih > target) {
            sw = (int) (ih * target);
        } else {
            sh = (int) (iw / target);
        }
        int sx = (iw - sw) / 2;
        int sy = (ih - sh) / 2;
        g.drawImage(art, r.x, r.y, r.x + r.width, r.y + r.height, sx, sy, sx + sw, sy + sh, null);
    }

    private void paintShade(Graphics2D g, Rectangle r, boolean selected) {
        if (!selected) {
            g.setColor(new Color(0, 0, 0, 90));
            g.fillRect(r.x, r.y, r.width, r.height);
        }
        int top = r.y + r.height / 2;
        g.setPaint(new GradientPaint(0, top, new Color(0, 0, 0, 0), 0, r.y + r.height, new Color(0, 0, 0, 215)));
        g.fillRect(r.x, top, r.width, r.y + r.height - top);
    }

    private void paintText(Graphics2D g, Rectangle r, String title, CardStatus status) {
        int pad = Math.max(8, r.width / 22);
        int maxWidth = r.width - 2 * pad;
        float titleSize = r.height * 0.115f;
        g.setFont(Glass.font(java.awt.Font.BOLD, titleSize));
        String shown = fit(g.getFontMetrics(), title, maxWidth);
        int statusY = r.y + r.height - pad;
        float statusSize = r.height * 0.062f;
        g.setFont(Glass.font(java.awt.Font.PLAIN, statusSize));
        FontMetrics sm = g.getFontMetrics();
        int dot = Math.max(6, (int) (statusSize * 0.55f));
        g.setColor(colorOf(status));
        g.fillOval(r.x + pad, statusY - sm.getAscent() / 2 - dot / 2 - 1, dot, dot);
        g.drawString(status.label(), r.x + pad + dot + dot / 2, statusY);
        g.setFont(Glass.font(java.awt.Font.BOLD, titleSize));
        g.setColor(Color.WHITE);
        g.drawString(shown, r.x + pad, statusY - sm.getHeight() - Math.max(2, (int) (titleSize * 0.12f)));
    }

    private static Color colorOf(CardStatus status) {
        switch (status) {
            case INSTALLED:
                return INSTALLED;
            case UPDATE_AVAILABLE:
                return UPDATE;
            default:
                return MISSING;
        }
    }

    /** Shortens text with an ellipsis until it fits the width. */
    static String fit(FontMetrics fm, String text, int maxWidth) {
        if (fm.stringWidth(text) <= maxWidth) {
            return text;
        }
        String cut = text;
        while (cut.length() > 1 && fm.stringWidth(cut + "…") > maxWidth) {
            cut = cut.substring(0, cut.length() - 1);
        }
        return cut + "…";
    }

    private Image grey(Image art) {
        if (!(art instanceof BufferedImage)) {
            return art;
        }
        Image cached = greyCache.get(art);
        if (cached == null) {
            BufferedImage src = (BufferedImage) art;
            BufferedImage gray = new ColorConvertOp(ColorSpace.getInstance(ColorSpace.CS_GRAY), null).filter(src, null);
            cached = gray;
            greyCache.put(art, cached);
        }
        return cached;
    }
}
