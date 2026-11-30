package com.skcraft.launcher.fancy;

import javax.swing.JButton;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;

/** A fully custom-painted rounded button for the action bar. The primary one (Launch) is larger and accented. */
final class PillButton extends JButton {

    private final boolean primary;

    PillButton(String text, boolean primary) {
        super(text);
        this.primary = primary;
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setRolloverEnabled(true);
        applyScale(1.0);
    }

    /** Resizes the font and the button for the given UI scale. */
    void applyScale(double scale) {
        setFont(Glass.font(primary ? java.awt.Font.BOLD : java.awt.Font.PLAIN, (float) (12.5 * scale * (primary ? 1.15 : 1))));
        FontMetrics fm = getFontMetrics(getFont());
        int padX = UiScale.px(primary ? 24 : 14, scale);
        int height = UiScale.px(primary ? 38 : 32, scale);
        setPreferredSize(new Dimension(fm.stringWidth(getText()) + 2 * padX, height));
        revalidate();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Glass.smooth(g);
        int w = getWidth();
        int h = getHeight();
        boolean down = getModel().isPressed();
        boolean over = getModel().isRollover();
        Color top = primary ? new Color(70, 170, 255) : new Color(255, 255, 255, over ? 70 : 38);
        Color bottom = primary ? new Color(30, 110, 215) : new Color(255, 255, 255, over ? 40 : 14);
        if (down) {
            top = top.darker();
            bottom = bottom.darker();
        }
        g2.setPaint(new GradientPaint(0, 0, top, 0, h, bottom));
        g2.fillRoundRect(0, 0, w - 1, h - 1, h, h);
        g2.setColor(new Color(255, 255, 255, primary ? 170 : (over ? 120 : 70)));
        g2.drawRoundRect(0, 0, w - 1, h - 1, h, h);
        if (hasFocus()) {
            g2.setColor(Glass.ACCENT);
            g2.drawRoundRect(2, 2, w - 5, h - 5, h - 4, h - 4);
        }
        FontMetrics fm = g2.getFontMetrics(getFont());
        g2.setFont(getFont());
        g2.setColor(isEnabled() ? Color.WHITE : new Color(255, 255, 255, 100));
        g2.drawString(getText(), (w - fm.stringWidth(getText())) / 2, (h - fm.getHeight()) / 2 + fm.getAscent());
        g2.dispose();
    }
}
