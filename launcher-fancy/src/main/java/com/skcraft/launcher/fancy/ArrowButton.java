package com.skcraft.launcher.fancy;

import javax.swing.JButton;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;

/** A small round translucent button with an arrow, used to page the carousel and the news. Never takes focus. */
final class ArrowButton extends JButton {

    /** Which way the arrow points. */
    enum Direction { UP, DOWN, LEFT, RIGHT }

    private final Direction direction;

    ArrowButton(Direction direction, String tooltip) {
        this.direction = direction;
        setToolTipText(tooltip);
        setFocusable(false);
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setRolloverEnabled(true);
    }

    /** Sets the button to a square of the given side length. */
    void setSide(int side) {
        Dimension d = new Dimension(side, side);
        setPreferredSize(d);
        setMinimumSize(d);
        setSize(d);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Glass.smooth(g);
        int w = getWidth();
        int h = getHeight();
        int alpha = !isEnabled() ? 35 : getModel().isPressed() ? 170 : getModel().isRollover() ? 120 : 80;
        g2.setColor(new Color(20, 26, 40, alpha + 60));
        g2.fillOval(0, 0, w - 1, h - 1);
        g2.setColor(new Color(255, 255, 255, isEnabled() ? 150 : 50));
        g2.drawOval(0, 0, w - 1, h - 1);
        g2.setColor(new Color(255, 255, 255, isEnabled() ? 235 : 70));
        g2.setStroke(new java.awt.BasicStroke(Math.max(2f, w / 10f), java.awt.BasicStroke.CAP_ROUND,
                java.awt.BasicStroke.JOIN_ROUND));
        g2.draw(chevron(w, h));
        g2.dispose();
    }

    private Path2D chevron(int w, int h) {
        double cx = w / 2.0;
        double cy = h / 2.0;
        double a = w * 0.14;
        double b = w * 0.07;
        Path2D p = new Path2D.Double();
        switch (direction) {
            case UP:
                p.moveTo(cx - a, cy + b); p.lineTo(cx, cy - b); p.lineTo(cx + a, cy + b);
                break;
            case DOWN:
                p.moveTo(cx - a, cy - b); p.lineTo(cx, cy + b); p.lineTo(cx + a, cy - b);
                break;
            case LEFT:
                p.moveTo(cx + b, cy - a); p.lineTo(cx - b, cy); p.lineTo(cx + b, cy + a);
                break;
            default:
                p.moveTo(cx - b, cy - a); p.lineTo(cx + b, cy); p.lineTo(cx - b, cy + a);
                break;
        }
        return p;
    }
}
