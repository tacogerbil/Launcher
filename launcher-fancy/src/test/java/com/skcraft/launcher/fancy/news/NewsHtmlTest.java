package com.skcraft.launcher.fancy.news;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class NewsHtmlTest {

    @Test
    public void titlesAreEscapedAndBulletsGrouped() {
        NewsItem item = new NewsItem("A <b> & B", Arrays.asList(
                new NewsBlock(NewsBlock.Kind.PARAGRAPH, "para"),
                new NewsBlock(NewsBlock.Kind.BULLET, "one"),
                new NewsBlock(NewsBlock.Kind.BULLET, "two"),
                new NewsBlock(NewsBlock.Kind.PARAGRAPH, "after")));
        String html = NewsHtml.build(Collections.singletonList(item), 12);
        assertTrue(html.contains("<h2>A &lt;b&gt; &amp; B</h2>"));
        assertTrue(html.contains("<p>para</p><ul><li>one</li><li>two</li></ul><p>after</p>"));
        assertTrue(html.contains("font-size: 12pt"));
    }

    @Test
    public void listIsClosedAtTheEndOfAnItem() {
        NewsItem item = new NewsItem("T", Collections.singletonList(new NewsBlock(NewsBlock.Kind.BULLET, "x")));
        String html = NewsHtml.build(Arrays.asList(item, item), 10);
        assertEquals(2, html.split("</ul>", -1).length - 1);
        assertFalse(html.contains("<ul></ul>"));
    }
}
