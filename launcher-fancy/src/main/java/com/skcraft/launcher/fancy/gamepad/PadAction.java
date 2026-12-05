package com.skcraft.launcher.fancy.gamepad;

import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

/** What a controller press turns into: a key press the launcher already understands. */
public enum PadAction {
    LEFT(KeyEvent.VK_LEFT, 0, true),
    RIGHT(KeyEvent.VK_RIGHT, 0, true),
    UP(KeyEvent.VK_UP, 0, true),
    DOWN(KeyEvent.VK_DOWN, 0, true),
    ENTER(KeyEvent.VK_ENTER, 0, false),
    ESCAPE(KeyEvent.VK_ESCAPE, 0, false),
    /** Opens the pack menu for the selected card (Shift+F10, the standard "context menu" key). */
    MENU(KeyEvent.VK_F10, InputEvent.SHIFT_DOWN_MASK, false),
    /** Check for updates. */
    REFRESH(KeyEvent.VK_F5, 0, false),
    /** Open the options. */
    OPTIONS(KeyEvent.VK_F2, 0, false),
    /** Toggle borderless fullscreen (F11). */
    FULLSCREEN(KeyEvent.VK_F11, 0, false),
    PAGE_UP(KeyEvent.VK_PAGE_UP, 0, true),
    PAGE_DOWN(KeyEvent.VK_PAGE_DOWN, 0, true);

    private final int keyCode;
    private final int modifiers;
    private final boolean repeats;

    PadAction(int keyCode, int modifiers, boolean repeats) {
        this.keyCode = keyCode;
        this.modifiers = modifiers;
        this.repeats = repeats;
    }

    /** The {@link KeyEvent} key code. */
    public int getKeyCode() {
        return keyCode;
    }

    /** The {@link InputEvent} extended modifier mask (for example SHIFT_DOWN_MASK). */
    public int getModifiers() {
        return modifiers;
    }

    /** Whether holding the button repeats the action. */
    public boolean repeats() {
        return repeats;
    }
}
