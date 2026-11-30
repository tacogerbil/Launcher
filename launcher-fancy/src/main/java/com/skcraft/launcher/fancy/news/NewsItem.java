package com.skcraft.launcher.fancy.news;

import lombok.Value;

import java.util.List;

/** One news entry: a plain-text title (not yet escaped) and its body blocks. */
@Value
public class NewsItem {

    String title;
    List<NewsBlock> blocks;
}
