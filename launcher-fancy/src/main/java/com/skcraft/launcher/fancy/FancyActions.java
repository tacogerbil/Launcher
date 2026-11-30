package com.skcraft.launcher.fancy;

import com.skcraft.launcher.Instance;

import java.awt.Component;

/** What the Fancy main panel asks the window to do. The window maps each onto the shared launcher logic. */
public interface FancyActions {

    /** Launch the given pack. */
    void launch(Instance instance);

    /** Show the per-pack popup menu (instance may be null for the list-wide menu). */
    void showMenu(Component component, int x, int y, Instance instance);

    /** Reload packs, check for a launcher update, and reload the news. */
    void refresh();

    /** Open the launcher options. */
    void showOptions();

    /** Download and apply the launcher self-update. */
    void selfUpdate();
}
