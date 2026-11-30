package com.skcraft.launcher.creator.branding;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class NewsPageTest {

    @Test
    public void rendersMarkdownIntoAFullHtmlPage() {
        String html = NewsPage.fromMarkdown("## Big news\n\nHello **world** and [x](https://e.com)\n\n- a\n- b\n", "My <Pack>");
        assertTrue(html.startsWith("<!DOCTYPE html>"));
        assertTrue(html.contains("<title>My &lt;Pack&gt; News</title>"));
        assertTrue(html.contains("<h2>Big news</h2>"));
        assertTrue(html.contains("<strong>world</strong>"));
        assertTrue(html.contains("href=\"https://e.com\">x</a>"));
        assertTrue(html.contains("<li>a</li>"));
    }

    @Test
    public void rawHtmlAndScriptLinksAreNeutralised() {
        String html = NewsPage.fromMarkdown("## T\n\n<script>alert(1)</script>\n\n[bad](javascript:alert(1))\n", "P");
        assertFalse(html.contains("<script>"));
        assertFalse(html.contains("javascript:"));
    }

    @Test
    public void nullMarkdownGivesAnEmptyBody() {
        assertTrue(NewsPage.fromMarkdown(null, "P").contains("<body>"));
    }
}
