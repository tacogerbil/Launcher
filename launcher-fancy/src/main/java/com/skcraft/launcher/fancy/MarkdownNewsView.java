package com.skcraft.launcher.fancy;

import com.skcraft.launcher.fancy.news.NewsHtml;
import com.skcraft.launcher.fancy.news.NewsItem;
import com.skcraft.launcher.swing.SwingHelper;

import javax.swing.BorderFactory;
import javax.swing.JEditorPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.ScrollPaneConstants;
import javax.swing.event.HyperlinkEvent;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Point;
import java.util.Collections;
import java.util.List;

/**
 * Shows parsed Markdown news as one scrollable HTML page. Scrolls with the wheel, the small arrow buttons on the
 * right edge, and {@link #scrollPage(int)}. Links open in the system browser.
 */
final class MarkdownNewsView extends JPanel {

    private final JEditorPane pane = new JEditorPane();
    private final JScrollPane scroll = new JScrollPane(pane, ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER,
            ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
    private final ArrowButton up = new ArrowButton(ArrowButton.Direction.UP, "Scroll up");
    private final ArrowButton down = new ArrowButton(ArrowButton.Direction.DOWN, "Scroll down");
    private List<NewsItem> items = Collections.emptyList();
    private int fontPt = 15;

    MarkdownNewsView() {
        super(new BorderLayout());
        setOpaque(false);
        pane.setContentType("text/html");
        pane.setEditable(false);
        pane.setFocusable(false);
        pane.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 8));
        pane.addHyperlinkListener(e -> {
            if (e.getEventType() == HyperlinkEvent.EventType.ACTIVATED && e.getURL() != null) {
                SwingHelper.openURL(e.getURL(), this);
            }
        });
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        pane.setOpaque(false);
        scroll.getViewport().addChangeListener(e -> updateArrows());
        scroll.addMouseWheelListener(e -> scrollBy(e.getWheelRotation() * lineHeight() * 3));
        pane.addMouseWheelListener(e -> scrollBy(e.getWheelRotation() * lineHeight() * 3));
        up.addActionListener(e -> scrollBy(-lineHeight() * 3));
        down.addActionListener(e -> scrollBy(lineHeight() * 3));
        add(scroll, BorderLayout.CENTER);
        add(arrowColumn(), BorderLayout.EAST);
        applyScale(1.0);
    }

    private JPanel arrowColumn() {
        JPanel column = new JPanel(new GridLayout(2, 1, 0, 6));
        column.setOpaque(false);
        column.add(up);
        column.add(down);
        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(column, BorderLayout.NORTH);
        holder.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 0));
        return holder;
    }

    /** Shows these news items from the top. */
    void setItems(List<NewsItem> newItems) {
        this.items = newItems;
        render();
    }

    /** Resizes text and arrows for the given UI scale. */
    void applyScale(double scale) {
        int side = UiScale.px(30, scale);
        up.setSide(side);
        down.setSide(side);
        int pt = Math.max(10, UiScale.px(13, scale));
        if (pt != fontPt) {
            fontPt = pt;
            render();
        }
    }

    private void render() {
        pane.setText(NewsHtml.build(items, fontPt));
        pane.setCaretPosition(0);
        updateArrows();
    }

    private int lineHeight() {
        return pane.getFontMetrics(pane.getFont()).getHeight() + 2;
    }

    /** Scrolls by a number of pixels (negative is up), stopping at the ends. */
    void scrollBy(int dy) {
        JViewport viewport = scroll.getViewport();
        int max = Math.max(0, pane.getHeight() - viewport.getHeight());
        int y = Math.max(0, Math.min(max, viewport.getViewPosition().y + dy));
        viewport.setViewPosition(new Point(0, y));
    }

    /** Scrolls by nearly one visible page; direction is 1 (down) or -1 (up). */
    void scrollPage(int direction) {
        scrollBy(direction * (int) (scroll.getViewport().getHeight() * 0.9));
    }

    private void updateArrows() {
        JViewport viewport = scroll.getViewport();
        int y = viewport.getViewPosition().y;
        up.setEnabled(y > 0);
        down.setEnabled(y < pane.getHeight() - viewport.getHeight());
    }

    @Override
    public Dimension getMinimumSize() {
        return new Dimension(0, 0);
    }
}
