package com.skcraft.launcher.fancy.gamepad;

import javax.swing.Timer;
import java.awt.KeyboardFocusManager;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Polls the controller about 60 times a second on the Swing thread and turns presses into key events for the
 * launcher. If the native library cannot load (or anything from Jamepad throws) it logs one line and does nothing:
 * the launcher simply runs without controller support.
 */
public final class GamepadService {

    private static final Logger log = Logger.getLogger(GamepadService.class.getName());
    private static final int POLL_MS = 16;

    private final PadSource source;
    private final PadMapper mapper = new PadMapper();
    private final KeyDispatcher dispatcher = new KeyDispatcher();
    private final Timer timer = new Timer(POLL_MS, e -> tick());

    GamepadService(PadSource source) {
        this.source = source;
    }

    /** Starts controller support with Jamepad. Returns null (after logging) if it is not available here. */
    public static GamepadService start() {
        try {
            GamepadService service = new GamepadService(JamepadSource.open());
            service.timer.start();
            return service;
        } catch (Throwable t) {
            log.log(Level.INFO, "Controller support unavailable: " + t);
            return null;
        }
    }

    /** Stops polling and shuts SDL down. Safe to call twice. */
    public void stop() {
        timer.stop();
        try {
            source.close();
        } catch (Throwable t) {
            log.log(Level.INFO, "Controller shutdown failed: " + t);
        }
    }

    private void tick() {
        try {
            PadSnapshot snapshot = source.poll();
            boolean active = KeyboardFocusManager.getCurrentKeyboardFocusManager().getActiveWindow() != null;
            List<PadAction> actions = mapper.poll(snapshot, System.nanoTime() / 1_000_000L, active);
            for (PadAction action : actions) {
                dispatcher.press(action);
            }
        } catch (Throwable t) {
            log.log(Level.WARNING, "Controller polling failed, controller support turned off: " + t);
            stop();
        }
    }
}
