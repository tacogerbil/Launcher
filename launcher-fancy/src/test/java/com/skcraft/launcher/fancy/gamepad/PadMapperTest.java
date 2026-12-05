package com.skcraft.launcher.fancy.gamepad;

import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class PadMapperTest {

    private PadMapper mapper;

    @Before
    public void setUp() {
        mapper = new PadMapper();
        mapper.poll(PadSnapshot.EMPTY, 0, true); // prime
    }

    private static PadSnapshot pad(PadButton... buttons) {
        return new PadSnapshot(buttons.length == 0 ? EnumSet.noneOf(PadButton.class)
                : EnumSet.copyOf(Arrays.asList(buttons)), 0f, 0f);
    }

    private static PadSnapshot stick(float x, float y) {
        return new PadSnapshot(EnumSet.noneOf(PadButton.class), x, y);
    }

    @Test
    public void buttonsMapToActionsOnPress() {
        assertEquals(Collections.singletonList(PadAction.ENTER), mapper.poll(pad(PadButton.A), 10, true));
        mapper.poll(PadSnapshot.EMPTY, 20, true);
        assertEquals(Collections.singletonList(PadAction.ESCAPE), mapper.poll(pad(PadButton.B), 30, true));
        mapper.poll(PadSnapshot.EMPTY, 40, true);
        assertEquals(Collections.singletonList(PadAction.MENU), mapper.poll(pad(PadButton.Y), 50, true));
        mapper.poll(PadSnapshot.EMPTY, 60, true);
        assertEquals(Collections.singletonList(PadAction.FULLSCREEN), mapper.poll(pad(PadButton.START), 70, true));
        assertEquals(java.awt.event.KeyEvent.VK_F11, PadAction.FULLSCREEN.getKeyCode());
        assertEquals(0, PadAction.FULLSCREEN.getModifiers());
        mapper.poll(PadSnapshot.EMPTY, 80, true);
        assertEquals(Collections.singletonList(PadAction.REFRESH), mapper.poll(pad(PadButton.X), 90, true));
        mapper.poll(PadSnapshot.EMPTY, 100, true);
        assertEquals(Collections.singletonList(PadAction.OPTIONS), mapper.poll(pad(PadButton.BACK), 110, true));
        mapper.poll(PadSnapshot.EMPTY, 120, true);
        assertEquals(Collections.singletonList(PadAction.PAGE_UP), mapper.poll(pad(PadButton.LB), 130, true));
        mapper.poll(PadSnapshot.EMPTY, 140, true);
        assertEquals(Collections.singletonList(PadAction.PAGE_DOWN), mapper.poll(pad(PadButton.RB), 150, true));
    }

    @Test
    public void heldButtonFiresOnceAndNeverRepeats() {
        assertEquals(1, mapper.poll(pad(PadButton.A), 0, true).size());
        assertTrue(mapper.poll(pad(PadButton.A), 5000, true).isEmpty());
        mapper.poll(PadSnapshot.EMPTY, 5010, true);
        assertEquals(1, mapper.poll(pad(PadButton.A), 5020, true).size());
    }

    @Test
    public void directionRepeatsAfterFirstDelay() {
        PadSnapshot left = pad(PadButton.LEFT);
        assertEquals(Collections.singletonList(PadAction.LEFT), mapper.poll(left, 1000, true));
        assertTrue(mapper.poll(left, 1399, true).isEmpty());
        assertEquals(1, mapper.poll(left, 1400, true).size());
        assertTrue(mapper.poll(left, 1519, true).isEmpty());
        assertEquals(1, mapper.poll(left, 1520, true).size());
        mapper.poll(PadSnapshot.EMPTY, 1530, true);
        assertEquals(1, mapper.poll(left, 1540, true).size()); // released: next press is fresh
    }

    @Test
    public void stickUsesDeadzoneAndStrongerAxis() {
        assertTrue(mapper.poll(stick(0.4f, 0f), 0, true).isEmpty());
        assertEquals(Collections.singletonList(PadAction.RIGHT), mapper.poll(stick(0.9f, 0.2f), 10, true));
        mapper.poll(PadSnapshot.EMPTY, 20, true);
        assertEquals(Collections.singletonList(PadAction.UP), mapper.poll(stick(0.3f, 0.8f), 30, true));
        mapper.poll(PadSnapshot.EMPTY, 40, true);
        assertEquals(Collections.singletonList(PadAction.DOWN), mapper.poll(stick(0f, -1f), 50, true));
        mapper.poll(PadSnapshot.EMPTY, 60, true);
        assertEquals(Collections.singletonList(PadAction.LEFT), mapper.poll(stick(-0.6f, 0f), 70, true));
    }

    @Test
    public void dpadAndStickTogetherFireOnce() {
        PadSnapshot both = new PadSnapshot(EnumSet.of(PadButton.LEFT), -1f, 0f);
        assertEquals(1, mapper.poll(both, 0, true).size());
    }

    @Test
    public void nothingFiresWhileInactiveAndHeldButtonsAreStaleOnActivation() {
        assertTrue(mapper.poll(pad(PadButton.A), 0, false).isEmpty());
        assertTrue(mapper.poll(pad(PadButton.A), 10, false).isEmpty());
        // launcher regains focus with A still held: not a new press, and no repeat either
        assertTrue(mapper.poll(pad(PadButton.A), 20, true).isEmpty());
        assertTrue(mapper.poll(pad(PadButton.A), 30, true).isEmpty());
        mapper.poll(PadSnapshot.EMPTY, 40, true);
        assertEquals(1, mapper.poll(pad(PadButton.A), 50, true).size());
    }

    @Test
    public void heldDirectionOnActivationDoesNotRepeat() {
        assertTrue(mapper.poll(pad(PadButton.RIGHT), 0, false).isEmpty());
        assertTrue(mapper.poll(pad(PadButton.RIGHT), 100, true).isEmpty());
        assertTrue(mapper.poll(pad(PadButton.RIGHT), 9000, true).isEmpty());
    }

    @Test
    public void disconnectedPadClearsHeldState() {
        mapper.poll(pad(PadButton.A), 0, true);
        List<PadAction> none = mapper.poll(null, 10, true);
        assertTrue(none.isEmpty());
        assertEquals(1, mapper.poll(pad(PadButton.A), 20, true).size());
    }
}
