package com.skcraft.launcher.fancy.gamepad;

import com.studiohartman.jamepad.Configuration;
import com.studiohartman.jamepad.ControllerManager;
import com.studiohartman.jamepad.ControllerState;

import java.util.EnumSet;
import java.util.Set;

/**
 * Reads controllers through Jamepad (SDL's game controller layer). Pads plugged in after start are picked up by
 * {@link ControllerManager#update()}. The first connected pad wins. This is the only class that touches Jamepad, so
 * a native load failure surfaces here, in {@link #open()}.
 */
public final class JamepadSource implements PadSource {

    private final ControllerManager manager;
    private final int maxControllers;

    private JamepadSource(ControllerManager manager, int maxControllers) {
        this.manager = manager;
        this.maxControllers = maxControllers;
    }

    /**
     * Loads the native library and starts SDL.
     *
     * @throws Exception (or an Error such as UnsatisfiedLinkError) if the platform is unsupported or SDL fails
     */
    public static JamepadSource open() throws Exception {
        Configuration config = new Configuration();
        ControllerManager manager = new ControllerManager(config);
        manager.initSDLGamepad();
        return new JamepadSource(manager, config.maxNumControllers);
    }

    @Override
    public PadSnapshot poll() {
        manager.update();
        for (int i = 0; i < maxControllers; i++) {
            ControllerState state = manager.getState(i);
            if (state.isConnected) {
                return toSnapshot(state);
            }
        }
        return null;
    }

    @Override
    public void close() {
        manager.quitSDLGamepad();
    }

    private static PadSnapshot toSnapshot(ControllerState s) {
        Set<PadButton> down = EnumSet.noneOf(PadButton.class);
        add(down, s.a, PadButton.A);
        add(down, s.b, PadButton.B);
        add(down, s.x, PadButton.X);
        add(down, s.y, PadButton.Y);
        add(down, s.start, PadButton.START);
        add(down, s.back, PadButton.BACK);
        add(down, s.lb, PadButton.LB);
        add(down, s.rb, PadButton.RB);
        add(down, s.dpadUp, PadButton.UP);
        add(down, s.dpadDown, PadButton.DOWN);
        add(down, s.dpadLeft, PadButton.LEFT);
        add(down, s.dpadRight, PadButton.RIGHT);
        // SDL reports stick-up as negative; PadSnapshot uses up = positive.
        return new PadSnapshot(down, s.leftStickX, -s.leftStickY);
    }

    private static void add(Set<PadButton> down, boolean pressed, PadButton button) {
        if (pressed) {
            down.add(button);
        }
    }
}
