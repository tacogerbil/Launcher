package com.skcraft.launcher.fancy;

import com.skcraft.launcher.Instance;

import java.awt.Image;

/**
 * Supplies the picture drawn on a pack's card. This is the one place to plug in per-pack pictures later:
 * implement it and pass it to {@code FancyMainPanel#setCardArt}. For now every card uses the Fancy background.
 */
public interface CardArt {

    /**
     * The picture for an instance.
     *
     * @param instance the pack
     * @return an image, or null to draw a plain dark card
     */
    Image imageFor(Instance instance);

    /** A supplier that gives every pack the same image. */
    static CardArt constant(final Image image) {
        return instance -> image;
    }
}
