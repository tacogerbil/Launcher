package com.skcraft.launcher.fancy.gamepad;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Turns controller readings into launcher actions. Pure logic: no clock, no windows, no native code.
 * <ul>
 * <li>An action fires when its input goes down. Directions and page keys then repeat while held.</li>
 * <li>While the launcher is not the active window nothing fires, and the first reading after it becomes active
 * only records what is already held, so a button held since the game was running does not fire.</li>
 * </ul>
 */
public final class PadMapper {

    /** Stick deflection that counts as a push. */
    public static final float DEADZONE = 0.5f;
    /** Delay before a held direction starts repeating. */
    public static final long FIRST_REPEAT_MS = 400;
    /** Gap between repeats. */
    public static final long REPEAT_MS = 120;

    private final Map<PadAction, Long> due = new EnumMap<>(PadAction.class);
    private boolean primed;

    /**
     * Feeds one reading.
     *
     * @param snapshot the controller reading, or null if no controller is connected
     * @param nowMs a monotonic time in milliseconds
     * @param active whether one of the launcher's windows is the active window
     * @return the actions to fire now, in a stable order
     */
    public List<PadAction> poll(PadSnapshot snapshot, long nowMs, boolean active) {
        if (!active) {
            primed = false;
            due.clear();
            return Collections.emptyList();
        }
        Set<PadAction> pressed = actionsFor(snapshot);
        if (!primed) {
            primed = true;
            due.clear();
            for (PadAction action : pressed) {
                due.put(action, Long.MAX_VALUE);
            }
            return Collections.emptyList();
        }
        due.keySet().retainAll(pressed);
        List<PadAction> fired = new ArrayList<>();
        for (PadAction action : pressed) {
            Long next = due.get(action);
            if (next == null) {
                fired.add(action);
                due.put(action, action.repeats() ? nowMs + FIRST_REPEAT_MS : Long.MAX_VALUE);
            } else if (nowMs >= next) {
                fired.add(action);
                due.put(action, nowMs + REPEAT_MS);
            }
        }
        return fired;
    }

    /** The actions a reading holds down right now. */
    static Set<PadAction> actionsFor(PadSnapshot snapshot) {
        Set<PadAction> out = EnumSet.noneOf(PadAction.class);
        if (snapshot == null) {
            return out;
        }
        Set<PadButton> down = snapshot.getDown();
        addIf(out, down.contains(PadButton.LEFT), PadAction.LEFT);
        addIf(out, down.contains(PadButton.RIGHT), PadAction.RIGHT);
        addIf(out, down.contains(PadButton.UP), PadAction.UP);
        addIf(out, down.contains(PadButton.DOWN), PadAction.DOWN);
        addStick(out, snapshot.getStickX(), snapshot.getStickY());
        addIf(out, down.contains(PadButton.A), PadAction.ENTER);
        addIf(out, down.contains(PadButton.B), PadAction.ESCAPE);
        addIf(out, down.contains(PadButton.Y), PadAction.MENU);
        addIf(out, down.contains(PadButton.START), PadAction.FULLSCREEN);
        addIf(out, down.contains(PadButton.X), PadAction.REFRESH);
        addIf(out, down.contains(PadButton.BACK), PadAction.OPTIONS);
        addIf(out, down.contains(PadButton.LB), PadAction.PAGE_UP);
        addIf(out, down.contains(PadButton.RB), PadAction.PAGE_DOWN);
        return out;
    }

    /** Only the stronger axis counts, so a diagonal push is not two presses. */
    private static void addStick(Set<PadAction> out, float x, float y) {
        if (Math.abs(x) >= Math.abs(y)) {
            addIf(out, x <= -DEADZONE, PadAction.LEFT);
            addIf(out, x >= DEADZONE, PadAction.RIGHT);
        } else {
            addIf(out, y >= DEADZONE, PadAction.UP);
            addIf(out, y <= -DEADZONE, PadAction.DOWN);
        }
    }

    private static void addIf(Set<PadAction> out, boolean condition, PadAction action) {
        if (condition) {
            out.add(action);
        }
    }
}
