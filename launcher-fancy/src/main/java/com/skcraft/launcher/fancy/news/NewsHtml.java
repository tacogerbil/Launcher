package com.skcraft.launcher.fancy.news;

import java.util.List;

/** Pure: builds the small HTML document shown in the news box from parsed news items. Every text is escaped. */
public final class NewsHtml {

    private NewsHtml() {
    }

    /**
     * Builds the HTML page.
     *
     * @param items the news items
     * @param fontPt the body font size in points
     */
    public static String build(List<NewsItem> items, int fontPt) {
        StringBuilder out = new StringBuilder();
        out.append("<html><head><style>")
                .append("body { font-family: SansSerif; font-size: ").append(fontPt).append("pt; color: #e6eaf2; }")
                .append("h2 { font-size: ").append(fontPt + 4).append("pt; color: #ffd479; margin-top: ")
                .append(fontPt).append("px; margin-bottom: 2px; }")
                .append("p { margin-top: 3px; margin-bottom: 3px; }")
                .append("ul { margin-top: 2px; margin-bottom: 2px; }")
                .append("a { color: #7cc4ff; }")
                .append("</style></head><body>");
        for (NewsItem item : items) {
            appendItem(out, item);
        }
        return out.append("</body></html>").toString();
    }

    private static void appendItem(StringBuilder out, NewsItem item) {
        out.append("<h2>").append(InlineHtml.escape(item.getTitle())).append("</h2>");
        boolean inList = false;
        for (NewsBlock block : item.getBlocks()) {
            boolean bullet = block.getKind() == NewsBlock.Kind.BULLET;
            if (bullet && !inList) {
                out.append("<ul>");
            } else if (!bullet && inList) {
                out.append("</ul>");
            }
            inList = bullet;
            out.append(bullet ? "<li>" : "<p>").append(block.getHtml()).append(bullet ? "</li>" : "</p>");
        }
        if (inList) {
            out.append("</ul>");
        }
    }
}
