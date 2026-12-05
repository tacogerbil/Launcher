package com.skcraft.launcher.fancy;

import javax.swing.JCheckBox;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;

/** The "Download modpack updates" option, drawn as a rounded toggle. It is a real checkbox: isSelected() works. */
final class PillToggle extends JCheckBox {

    private int box = 18;
    private int gap = 8;

    PillToggle(String text) {
        super(text, true);
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setRolloverEnabled(true);
        applyScale(1.0);
    }

    /** Resizes the font and the toggle for the given UI scale. */
    void applyScale(double scale) {
        setFont(Glass.font(java.awt.Font.PLAIN, (float) (12.5 * scale)));
        box = UiScale.px(15, scale);
        gap = UiScale.px(8, scale);
        FontMetrics fm = getFontMetrics(getFont());
        int width = UiScale.px(12, scale) * 2 + box + gap + fm.stringWidth(getText());
        setPreferredSize(new Dimension(width, UiScale.px(32, scale)));
        revalidate();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Glass.smooth(g);
        int w = getWidth();
        int h = getHeight();
        boolean enabled = isEnabled();
        boolean rollover = enabled && getModel().isRollover();
        g2.setColor(new Color(255, 255, 255, rollover ? 50 : (enabled ? 22 : 14)));
        g2.fillRoundRect(0, 0, w - 1, h - 1, h, h);
        g2.setColor(new Color(255, 255, 255, enabled && hasFocus() ? 200 : (enabled ? 60 : 35)));
        g2.drawRoundRect(0, 0, w - 1, h - 1, h, h);
        int bx = h / 2 - box / 2 + 4;
        int by = (h - box) / 2;
        Color accent = enabled ? Glass.ACCENT : new Color(Glass.ACCENT.getRed(), Glass.ACCENT.getGreen(),
                Glass.ACCENT.getBlue(), 120);
        g2.setColor(isSelected() ? accent : new Color(255, 255, 255, enabled ? 60 : 30));
        g2.fillRoundRect(bx, by, box, box, box / 3, box / 3);
        if (isSelected()) {
            g2.setColor(new Color(10, 20, 40, enabled ? 255 : 160));
            g2.setStroke(new java.awt.BasicStroke(Math.max(2f, box / 8f), java.awt.BasicStroke.CAP_ROUND,
                    java.awt.BasicStroke.JOIN_ROUND));
            g2.drawPolyline(new int[]{bx + box / 5, bx + box * 2 / 5, bx + box * 4 / 5},
                    new int[]{by + box / 2, by + box * 7 / 10, by + box * 3 / 10}, 3);
        }
        FontMetrics fm = g2.getFontMetrics(getFont());
        g2.setFont(getFont());
        g2.setColor(enabled ? Color.WHITE : new Color(255, 255, 255, 140));
        g2.drawString(getText(), bx + box + gap, (h - fm.getHeight()) / 2 + fm.getAscent());
        g2.dispose();
    }
}
