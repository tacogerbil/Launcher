package com.skcraft.launcher.fancy;

import org.junit.Test;

import java.awt.Dimension;
import java.awt.Rectangle;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class WindowPlacementTest {

    @Test
    public void autoFullscreenMatchesSmallLogicalScreensOnly() {
        assertTrue(WindowPlacement.shouldAutoFullscreen(new Rectangle(0, 0, 1280, 720)));  // ROG Ally X at 150%
        assertTrue(WindowPlacement.shouldAutoFullscreen(new Rectangle(0, 0, 1280, 800)));  // Steam Deck
        assertTrue(WindowPlacement.shouldAutoFullscreen(new Rectangle(0, 0, 800, 600)));
        assertFalse(WindowPlacement.shouldAutoFullscreen(new Rectangle(0, 0, 1920, 1080)));
        assertFalse(WindowPlacement.shouldAutoFullscreen(new Rectangle(0, 0, 1366, 768)));
        assertFalse(WindowPlacement.shouldAutoFullscreen(new Rectangle(0, 0, 1280, 1024)));
        assertFalse(WindowPlacement.shouldAutoFullscreen(null));
        assertFalse(WindowPlacement.shouldAutoFullscreen(new Rectangle(0, 0, 0, 0)));
    }

    @Test
    public void savedChoiceOverridesAutoRule() {
        Rectangle small = new Rectangle(0, 0, 1280, 720);
        Rectangle large = new Rectangle(0, 0, 1920, 1080);
        assertTrue(WindowPlacement.resolveFullscreen(null, small));
        assertFalse(WindowPlacement.resolveFullscreen(null, large));
        assertFalse(WindowPlacement.resolveFullscreen(Boolean.FALSE, small));
        assertTrue(WindowPlacement.resolveFullscreen(Boolean.TRUE, large));
    }

    @Test
    public void boundsOnScreenAcceptsVisibleAndRejectsOffscreenOrTiny() {
        List<Rectangle> single = Collections.singletonList(new Rectangle(0, 0, 1920, 1080));
        assertTrue(WindowPlacement.isOnAnyScreen(new Rectangle(100, 100, 1280, 800), single));
        // Mostly off-screen to the right (only 10px visible) -> rejected
        assertFalse(WindowPlacement.isOnAnyScreen(new Rectangle(1910, 100, 1280, 800), single));
        // Completely on an unplugged second monitor -> rejected
        assertFalse(WindowPlacement.isOnAnyScreen(new Rectangle(2000, 100, 1280, 800), single));
        // Degenerate / corrupt size -> rejected
        assertFalse(WindowPlacement.isOnAnyScreen(new Rectangle(100, 100, 0, 0), single));
        assertFalse(WindowPlacement.isOnAnyScreen(null, single));
        assertFalse(WindowPlacement.isOnAnyScreen(new Rectangle(100, 100, 1280, 800), Collections.emptyList()));
    }

    @Test
    public void boundsOnSecondaryOrNegativeCoordMonitorAreAccepted() {
        List<Rectangle> dual = Arrays.asList(
                new Rectangle(-1920, 0, 1920, 1080),
                new Rectangle(0, 0, 1920, 1080)
        );
        assertTrue(WindowPlacement.isOnAnyScreen(new Rectangle(-1600, 120, 1280, 800), dual));
        assertFalse(WindowPlacement.isOnAnyScreen(new Rectangle(-4000, 120, 1280, 800), dual));
    }

    @Test
    public void defaultCentredBoundsClampsAndCentres() {
        Rectangle bounds = WindowPlacement.defaultCentredBounds(
                new Rectangle(0, 0, 1920, 1040), new Dimension(1024, 640), new Dimension(1280, 800));
        assertEquals(new Rectangle(320, 120, 1280, 800), bounds);
    }
}
