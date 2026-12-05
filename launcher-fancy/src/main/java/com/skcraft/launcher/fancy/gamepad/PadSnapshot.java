package com.skcraft.launcher.fancy.gamepad;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/** An immutable reading of one controller: which buttons are down and where the left stick is. */
public final class PadSnapshot {

    /** Nothing pressed, stick centred. */
    public static final PadSnapshot EMPTY = new PadSnapshot(EnumSet.noneOf(PadButton.class), 0f, 0f);

    private final Set<PadButton> down;
    private final float stickX;
    private final float stickY;

    /**
     * @param down the buttons held down
     * @param stickX left stick, -1 (left) to 1 (right)
     * @param stickY left stick, -1 (down) to 1 (up)
     */
    public PadSnapshot(Set<PadButton> down, float stickX, float stickY) {
        Set<PadButton> copy = EnumSet.noneOf(PadButton.class);
        copy.addAll(down);
        this.down = Collections.unmodifiableSet(copy);
        this.stickX = stickX;
        this.stickY = stickY;
    }

    /** The buttons held down. */
    public Set<PadButton> getDown() {
        return down;
    }

    /** Left stick horizontal, -1 (left) to 1 (right). */
    public float getStickX() {
        return stickX;
    }

    /** Left stick vertical, -1 (down) to 1 (up). */
    public float getStickY() {
        return stickY;
    }
}
