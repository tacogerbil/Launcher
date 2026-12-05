package com.skcraft.launcher.fancy.gamepad;

/** Where controller readings come from. The real one wraps Jamepad; tests use a fake. */
public interface PadSource {

    /** Reads the current state; null if no controller is connected. Must be cheap: it is called about 60 times a second. */
    PadSnapshot poll();

    /** Releases native resources. */
    void close();
}
