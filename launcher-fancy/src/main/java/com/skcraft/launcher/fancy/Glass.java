package com.skcraft.launcher.fancy;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** Shared painting helpers: the rounded translucent "glass" panel look and smooth drawing. */
final class Glass {

    static final Color PANEL_FILL = new Color(12, 16, 26, 165);
    static final Color PANEL_EDGE = new Color(255, 255, 255, 55);
    static final Color ACCENT = new Color(110, 190, 255);

    private Glass() {
    }

    /** A copy of the graphics with antialiasing on for shapes and text. */
    static Graphics2D smooth(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g2;
    }

    /** Fills a rounded translucent panel with a thin light edge. */
    static void paintPanel(Graphics g, int width, int height, int arc) {
        Graphics2D g2 = smooth(g);
        g2.setColor(PANEL_FILL);
        g2.fillRoundRect(0, 0, width - 1, height - 1, arc, arc);
        g2.setColor(PANEL_EDGE);
        g2.drawRoundRect(0, 0, width - 1, height - 1, arc, arc);
        g2.dispose();
    }

    /** A sans-serif font of the given size in pixels. */
    static Font font(int style, float size) {
        return new Font(Font.SANS_SERIF, style, 1).deriveFont(style, size);
    }
}
