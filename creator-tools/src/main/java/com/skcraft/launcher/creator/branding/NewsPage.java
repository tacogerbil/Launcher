package com.skcraft.launcher.creator.branding;

import org.commonmark.node.Node;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;

/** Pure: turns news.md into the simple news.html page that Classic and older launchers show. */
public final class NewsPage {

    private static final Parser PARSER = Parser.builder().build();
    // Raw HTML in the Markdown is escaped and javascript: style links are dropped.
    private static final HtmlRenderer RENDERER = HtmlRenderer.builder().escapeHtml(true).sanitizeUrls(true).build();

    private NewsPage() {
    }

    /**
     * Renders the page.
     *
     * @param markdown the contents of news.md
     * @param displayName the launcher's display name, used as the page title
     * @return a complete HTML document
     */
    public static String fromMarkdown(String markdown, String displayName) {
        Node document = PARSER.parse(markdown == null ? "" : markdown);
        String title = StarterFiles.escapeHtml(displayName);
        return "<!DOCTYPE html>\n<html>\n<head>\n<meta charset=\"utf-8\">\n<title>" + title + " News</title>\n"
                + "<style>body { color: #ffffff; font-family: Verdana, sans-serif; margin: 0; padding: 20px; "
                + "font-size: 12pt; } a { color: #7cc4ff; }</style>\n</head>\n<body>\n"
                + RENDERER.render(document) + "</body>\n</html>\n";
    }
}
