package com.skcraft.launcher.fancy;

import com.skcraft.launcher.Instance;

import java.awt.Component;

/** What the carousel asks of the window: launch a pack, or show the per-pack popup menu. */
interface CarouselListener {

    /** A card was double-clicked (or Enter pressed): launch it. */
    void launchRequested(Instance instance);

    /** Right-click or long-press: show the popup menu; {@code instance} is null when no card was hit. */
    void menuRequested(Component component, int x, int y, Instance instance);

    /** The user selected a different pack card. */
    default void selectionChanged(String instanceName) {
    }
}
