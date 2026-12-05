package com.skcraft.launcher.fancy;

import javax.swing.JButton;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;

/**
 * Small round glass icon button for the top-right window controls (fullscreen toggle and fullscreen close).
 * Never takes keyboard focus so arrow/Enter/F11 navigation stays with the main panel.
 */
final class WindowIconButton extends JButton {

    /** Vector icon drawn inside the circular glass button. */
    enum Icon { ENTER_FULLSCREEN, EXIT_FULLSCREEN, CLOSE }

    private Icon icon;

    WindowIconButton(Icon icon, String tooltip) {
        this.icon = icon;
        setToolTipText(tooltip);
        setFocusable(false);
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setRolloverEnabled(true);
    }

    /** Updates the icon and tooltip (used when toggling between windowed and fullscreen). */
    void setIconState(Icon icon, String tooltip) {
        this.icon = icon;
        setToolTipText(tooltip);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Glass.smooth(g);
        int w = getWidth();
        int h = getHeight();
        boolean down = getModel().isPressed();
        boolean over = getModel().isRollover();
        paintGlassCircle(g2, w, h, down, over);
        paintIcon(g2, w, h);
        g2.dispose();
    }

    private void paintGlassCircle(Graphics2D g2, int w, int h, boolean down, boolean over) {
        int baseAlpha = down ? 195 : over ? 165 : 130;
        g2.setColor(new Color(12, 16, 26, baseAlpha));
        g2.fillOval(0, 0, w - 1, h - 1);
        Color top = new Color(255, 255, 255, down ? 30 : over ? 75 : 42);
        Color bottom = new Color(255, 255, 255, down ? 12 : over ? 36 : 14);
        g2.setPaint(new GradientPaint(0, 0, top, 0, h, bottom));
        g2.fillOval(0, 0, w - 1, h - 1);
        g2.setColor(new Color(255, 255, 255, over ? 150 : 85));
        g2.drawOval(0, 0, w - 1, h - 1);
    }

    private void paintIcon(Graphics2D g2, int w, int h) {
        g2.setColor(new Color(255, 255, 255, getModel().isRollover() ? 255 : 225));
        float stroke = Math.max(1.6f, w / 16f);
        g2.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        if (icon == Icon.CLOSE) {
            double m = w * 0.33;
            g2.draw(new Line2D.Double(m, m, w - m, h - m));
            g2.draw(new Line2D.Double(w - m, m, m, h - m));
        } else if (icon == Icon.ENTER_FULLSCREEN) {
            g2.draw(outwardBrackets(w, h));
        } else {
            g2.draw(inwardBrackets(w, h));
        }
    }

    private static Path2D outwardBrackets(int w, int h) {
        double m = w * 0.28;
        double arm = w * 0.16;
        Path2D p = new Path2D.Double();
        corner(p, m, m + arm, m, m, m + arm, m);
        corner(p, w - m - arm, m, w - m, m, w - m, m + arm);
        corner(p, m, h - m - arm, m, h - m, m + arm, h - m);
        corner(p, w - m - arm, h - m, w - m, h - m, w - m, h - m - arm);
        return p;
    }

    private static Path2D inwardBrackets(int w, int h) {
        double outer = w * 0.25;
        double inner = w * 0.42;
        Path2D p = new Path2D.Double();
        corner(p, outer, inner, inner, inner, inner, outer);
        corner(p, w - outer, inner, w - inner, inner, w - inner, outer);
        corner(p, outer, h - inner, inner, h - inner, inner, h - outer);
        corner(p, w - outer, h - inner, w - inner, h - inner, w - inner, h - outer);
        return p;
    }

    private static void corner(Path2D p, double x1, double y1, double cx, double cy, double x2, double y2) {
        p.moveTo(x1, y1);
        p.lineTo(cx, cy);
        p.lineTo(x2, y2);
    }
}
