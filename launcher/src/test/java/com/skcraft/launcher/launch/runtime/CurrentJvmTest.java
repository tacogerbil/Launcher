package com.skcraft.launcher.launch.runtime;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CurrentJvmTest {

    @Test
    public void readsOldAndNewVersionStyles() {
        assertEquals(8, CurrentJvm.majorOf("1.8.0_292"));
        assertEquals(17, CurrentJvm.majorOf("17.0.15"));
        assertEquals(21, CurrentJvm.majorOf("21"));
        assertEquals(25, CurrentJvm.majorOf("25-ea"));
        assertEquals(0, CurrentJvm.majorOf(null));
        assertEquals(0, CurrentJvm.majorOf("garbage"));
    }

    @Test
    public void currentJvmIsChosenOnlyOnAnExactMajorMatch() {
        assertTrue(CurrentJvm.hasMajor("17.0.15", 17));
        assertTrue(CurrentJvm.hasMajor("1.8.0_292", 8));
        assertFalse(CurrentJvm.hasMajor("21.0.1", 17));
        assertFalse(CurrentJvm.hasMajor("garbage", 0));
    }
}
