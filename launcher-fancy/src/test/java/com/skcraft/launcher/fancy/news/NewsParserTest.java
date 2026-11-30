package com.skcraft.launcher.fancy.news;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class NewsParserTest {

    private static final String SAMPLE = "Intro text that is ignored\n\n"
            + "## First item\n\nHello **bold** and *italic* text.\n\n- one\n- two with [a link](https://example.com/x?a=1&b=2)\n\n"
            + "## Second item\n\nJust a paragraph.\n";

    @Test
    public void eachSecondLevelHeadingStartsAnItemInOrder() {
        List<NewsItem> items = NewsParser.parse(SAMPLE);
        assertEquals(2, items.size());
        assertEquals("First item", items.get(0).getTitle());
        assertEquals("Second item", items.get(1).getTitle());
    }

    @Test
    public void bodyBlocksCarryInlineFormatting() {
        List<NewsBlock> blocks = NewsParser.parse(SAMPLE).get(0).getBlocks();
        assertEquals(3, blocks.size());
        assertEquals(NewsBlock.Kind.PARAGRAPH, blocks.get(0).getKind());
        assertEquals("Hello <b>bold</b> and <i>italic</i> text.", blocks.get(0).getHtml());
        assertEquals(NewsBlock.Kind.BULLET, blocks.get(1).getKind());
        assertEquals("one", blocks.get(1).getHtml());
        assertEquals("two with <a href=\"https://example.com/x?a=1&amp;b=2\">a link</a>", blocks.get(2).getHtml());
    }

    @Test
    public void textIsEscapedAndRawHtmlSkipped() {
        List<NewsItem> items = NewsParser.parse("## T <b>\n\n1 < 2 & \"q\" <script>alert(1)</script>\n\n<div>raw</div>\n");
        assertEquals("T", items.get(0).getTitle());
        assertEquals(1, items.get(0).getBlocks().size());
        String html = items.get(0).getBlocks().get(0).getHtml();
        assertFalse(html.contains("<script"));
        assertTrue(html.startsWith("1 &lt; 2 &amp; &quot;q&quot;"));
    }

    @Test
    public void unsafeLinkSchemesBecomePlainText() {
        String html = NewsParser.parse("## T\n\n[click](javascript:alert(1)) and ![pic](http://x/y.png)\n")
                .get(0).getBlocks().get(0).getHtml();
        assertEquals("click and pic", html);
    }

    @Test
    public void tablesCodeAndQuotesNeverCrash() {
        String md = "## T\n\n| a | b |\n|---|---|\n| 1 | 2 |\n\n```\ncode <x>\n```\n\n> quoted\n\n---\n\n### Sub\n\n1. first\n2. second\n";
        List<NewsBlock> blocks = NewsParser.parse(md).get(0).getBlocks();
        assertTrue(blocks.size() >= 5);
        assertTrue(blocks.get(1).getHtml().contains("&lt;x&gt;"));
    }

    @Test
    public void emptyOrHeadinglessInputGivesNoItems() {
        assertTrue(NewsParser.parse(null).isEmpty());
        assertTrue(NewsParser.parse("").isEmpty());
        assertTrue(NewsParser.parse("# Only top heading\n\ntext\n").isEmpty());
    }

    @Test
    public void headingWithNoBodyStillMakesAnItem() {
        List<NewsItem> items = NewsParser.parse("## Lonely\n");
        assertEquals(1, items.size());
        assertTrue(items.get(0).getBlocks().isEmpty());
    }
}
