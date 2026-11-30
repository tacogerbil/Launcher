package com.skcraft.launcher.fancy.news;

import lombok.Value;

/** One block of a news item: a paragraph or a bullet, already converted to simple, escaped inline HTML. */
@Value
public class NewsBlock {

    /** The kinds of block the news box can show. */
    public enum Kind { PARAGRAPH, BULLET }

    Kind kind;

    /** Inline HTML limited to b, i, tt, br and a (http/https/mailto links); all text is escaped. */
    String html;
}
