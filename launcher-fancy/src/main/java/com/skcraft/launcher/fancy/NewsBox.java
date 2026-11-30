package com.skcraft.launcher.fancy;

import com.skcraft.launcher.Launcher;
import com.skcraft.launcher.swing.WebpagePanel;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Graphics;
import java.net.URL;

/**
 * The "Current Chatter" panel. Shows Markdown news when {@code newsMarkdownUrl} is configured and loads; otherwise
 * falls back to the classic web page panel for {@code newsUrl}, exactly as the Classic window does.
 */
final class NewsBox extends JPanel {

    private static final String LOADING = "loading";
    private static final String MARKDOWN = "markdown";
    private static final String WEB = "web";

    private final Launcher launcher;
    private final JLabel title = new JLabel();
    private final JLabel loading = new JLabel("...");
    private final MarkdownNewsView markdown = new MarkdownNewsView();
    private final CardLayout cards = new CardLayout();
    private final JPanel body = new JPanel(cards);
    private WebpagePanel web;
    private int generation;
    private int arc = 24;

    NewsBox(Launcher launcher) {
        super(new BorderLayout());
        this.launcher = launcher;
        setOpaque(false);
        title.setText(FancyText.tr("fancy.news.title", "Current Chatter"));
        title.setForeground(Color.WHITE);
        body.setOpaque(false);
        loading.setForeground(new Color(255, 255, 255, 150));
        loading.setHorizontalAlignment(JLabel.CENTER);
        body.add(loading, LOADING);
        body.add(markdown, MARKDOWN);
        add(title, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
        applyScale(1.0);
    }

    /** (Re)loads the news: Markdown first, the web page as fallback. */
    void reload() {
        final int current = ++generation;
        URL url = launcher.getNewsMarkdownURL();
        if (url == null) {
            showWeb();
            return;
        }
        cards.show(body, LOADING);
        NewsLoader.load(url, items -> {
            if (current == generation) {
                markdown.setItems(items);
                cards.show(body, MARKDOWN);
            }
        }, () -> {
            if (current == generation) {
                showWeb();
            }
        });
    }

    private void showWeb() {
        URL url = launcher.getNewsURL();
        if (web == null) {
            web = WebpagePanel.forURL(url, false);
            web.setBrowserBorder(BorderFactory.createEmptyBorder());
            body.add(web, WEB);
        } else {
            web.browse(url, false);
        }
        cards.show(body, WEB);
    }

    /** Scrolls the Markdown news by a page (1 down, -1 up). Does nothing while the web page fallback is shown. */
    void scrollPage(int direction) {
        markdown.scrollPage(direction);
    }

    /** Resizes the title, margins and text for the given UI scale. */
    void applyScale(double scale) {
        title.setFont(Glass.font(java.awt.Font.BOLD, (float) (20 * scale)));
        int pad = UiScale.px(16, scale);
        setBorder(BorderFactory.createEmptyBorder(UiScale.px(12, scale), pad, pad, UiScale.px(12, scale)));
        title.setBorder(BorderFactory.createEmptyBorder(0, 0, UiScale.px(6, scale), 0));
        loading.setFont(Glass.font(java.awt.Font.PLAIN, (float) (14 * scale)));
        arc = UiScale.px(26, scale);
        markdown.applyScale(scale);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Glass.paintPanel(g, getWidth(), getHeight(), arc);
    }
}
