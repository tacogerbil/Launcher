package com.skcraft.launcher.fancy;

import java.awt.Rectangle;

/** Pure: how the main window is divided into the card carousel, the news box and the action bar. */
public final class MainGeometry {

    private static final int MAX_CONTENT_WIDTH = 1400;
    private static final double CAROUSEL_SHARE = 0.68;

    public final Rectangle carousel;
    public final Rectangle news;
    public final Rectangle bar;

    private MainGeometry(Rectangle carousel, Rectangle news, Rectangle bar) {
        this.carousel = carousel;
        this.news = news;
        this.bar = bar;
    }

    /** Divides a window of the given content size. The carousel spans the full width; news and bar are centred. */
    public static MainGeometry compute(int width, int height) {
        double s = UiScale.forSize(width, height);
        int margin = UiScale.px(16, s);
        int gap = UiScale.px(10, s);
        int barH = UiScale.px(50, s);
        int contentW = Math.max(0, Math.min(width - 2 * margin, UiScale.px(MAX_CONTENT_WIDTH, s)));
        int contentX = (width - contentW) / 2;
        int free = Math.max(0, height - 2 * margin - barH - 2 * gap);
        int carouselH = (int) (free * CAROUSEL_SHARE);
        int newsH = free - carouselH;
        Rectangle carousel = new Rectangle(0, margin, width, carouselH);
        Rectangle news = new Rectangle(contentX, margin + carouselH + gap, contentW, newsH);
        Rectangle bar = new Rectangle(contentX, news.y + newsH + gap, contentW, barH);
        return new MainGeometry(carousel, news, bar);
    }
}
