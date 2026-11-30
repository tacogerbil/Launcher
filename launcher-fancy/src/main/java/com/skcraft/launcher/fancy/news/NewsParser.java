package com.skcraft.launcher.fancy.news;

import org.commonmark.node.BlockQuote;
import org.commonmark.node.FencedCodeBlock;
import org.commonmark.node.Heading;
import org.commonmark.node.IndentedCodeBlock;
import org.commonmark.node.ListBlock;
import org.commonmark.node.Node;
import org.commonmark.node.Paragraph;
import org.commonmark.parser.Parser;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure: turns a {@code news.md} file into a list of {@link NewsItem}s, newest first as written. Each level-2
 * heading starts one item; text before the first one is ignored. Never throws on odd input.
 */
public final class NewsParser {

    private static final Parser PARSER = Parser.builder().build();

    private NewsParser() {
    }

    /**
     * Parses Markdown into news items.
     *
     * @param markdown the file text, may be null
     * @return the items in file order; empty if there are none
     */
    public static List<NewsItem> parse(String markdown) {
        List<NewsItem> items = new ArrayList<>();
        if (markdown == null) {
            return items;
        }
        String title = null;
        List<NewsBlock> blocks = new ArrayList<>();
        for (Node n = PARSER.parse(markdown).getFirstChild(); n != null; n = n.getNext()) {
            if (n instanceof Heading && ((Heading) n).getLevel() == 2) {
                addItem(items, title, blocks);
                title = InlineHtml.plainText(n);
                blocks = new ArrayList<>();
            } else if (title != null) {
                addBlocks(blocks, n);
            }
        }
        addItem(items, title, blocks);
        return items;
    }

    private static void addItem(List<NewsItem> items, String title, List<NewsBlock> blocks) {
        if (title != null) {
            items.add(new NewsItem(title, blocks));
        }
    }

    private static void addBlocks(List<NewsBlock> blocks, Node n) {
        if (n instanceof Paragraph) {
            addIfText(blocks, NewsBlock.Kind.PARAGRAPH, InlineHtml.of(n));
        } else if (n instanceof Heading) {
            addIfText(blocks, NewsBlock.Kind.PARAGRAPH, "<b>" + InlineHtml.of(n) + "</b>");
        } else if (n instanceof ListBlock) {
            addListItems(blocks, (ListBlock) n);
        } else if (n instanceof BlockQuote) {
            for (Node c = n.getFirstChild(); c != null; c = c.getNext()) {
                addBlocks(blocks, c);
            }
        } else if (n instanceof FencedCodeBlock) {
            addCode(blocks, ((FencedCodeBlock) n).getLiteral());
        } else if (n instanceof IndentedCodeBlock) {
            addCode(blocks, ((IndentedCodeBlock) n).getLiteral());
        }
        // Thematic breaks and raw HTML blocks are skipped.
    }

    private static void addListItems(List<NewsBlock> blocks, ListBlock list) {
        for (Node item = list.getFirstChild(); item != null; item = item.getNext()) {
            for (Node c = item.getFirstChild(); c != null; c = c.getNext()) {
                if (c instanceof Paragraph) {
                    addIfText(blocks, NewsBlock.Kind.BULLET, InlineHtml.of(c));
                } else if (c instanceof ListBlock) {
                    addListItems(blocks, (ListBlock) c);
                }
            }
        }
    }

    private static void addCode(List<NewsBlock> blocks, String literal) {
        addIfText(blocks, NewsBlock.Kind.PARAGRAPH, "<tt>" + InlineHtml.escape(literal.trim()) + "</tt>");
    }

    private static void addIfText(List<NewsBlock> blocks, NewsBlock.Kind kind, String html) {
        String stripped = html.replace("<b>", "").replace("</b>", "").replace("<tt>", "").replace("</tt>", "").trim();
        if (!stripped.isEmpty()) {
            blocks.add(new NewsBlock(kind, html));
        }
    }
}
