package com.skcraft.launcher.fancy.gamepad;

import java.awt.Component;
import java.awt.KeyboardFocusManager;
import java.awt.Window;
import java.awt.event.KeyEvent;

/** Posts a key press and release to whatever has keyboard focus, the way a real keyboard would. Call on the EDT. */
public final class KeyDispatcher {

    /**
     * Sends KEY_PRESSED then KEY_RELEASED for the action through the focus manager, so key bindings, popup menus
     * and dialogs all see it.
     *
     * @return false if nothing in the launcher has focus to receive it
     */
    public boolean press(PadAction action) {
        KeyboardFocusManager manager = KeyboardFocusManager.getCurrentKeyboardFocusManager();
        Component target = manager.getFocusOwner();
        if (target == null) {
            Window active = manager.getActiveWindow();
            target = active == null ? null : active.getFocusOwner() != null ? active.getFocusOwner() : active;
        }
        if (target == null) {
            return false;
        }
        long when = System.currentTimeMillis();
        manager.dispatchEvent(event(target, KeyEvent.KEY_PRESSED, when, action));
        manager.dispatchEvent(event(target, KeyEvent.KEY_RELEASED, when, action));
        return true;
    }

    private static KeyEvent event(Component target, int id, long when, PadAction action) {
        return new KeyEvent(target, id, when, action.getModifiers(), action.getKeyCode(), KeyEvent.CHAR_UNDEFINED);
    }
}
