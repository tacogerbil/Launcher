package com.skcraft.launcher.model.modpack;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class CardImagesTest {

    @Test
    public void lowercasesAndReplacesSpaces() {
        assertEquals("my-cool-pack", CardImages.key("My Cool Pack"));
    }

    @Test
    public void keepsDotsUnderscoresAndDashes() {
        assertEquals("pack_1.7.31-beta", CardImages.key("Pack_1.7.31-Beta"));
    }

    @Test
    public void replacesUnicodeAndPunctuationPerChar() {
        assertEquals("caf-", CardImages.key("Café"));
        
        assertEquals("a-b-c", CardImages.key("a:b?c"));
    }

    @Test
    public void relativePathIsUnderCards() {
        assertEquals("cards/my-pack.png", CardImages.relativePath("My Pack"));
    }
}
