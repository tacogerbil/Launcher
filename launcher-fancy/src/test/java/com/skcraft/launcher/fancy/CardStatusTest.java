package com.skcraft.launcher.fancy;

import com.skcraft.launcher.Instance;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CardStatusTest {

    private static Instance instance(boolean installed, boolean updatePending) {
        Instance i = new Instance();
        i.setInstalled(installed);
        i.setUpdatePending(updatePending);
        return i;
    }

    @Test
    public void statusFollowsInstanceFlags() {
        assertEquals(CardStatus.INSTALLED, CardStatus.of(instance(true, false)));
        assertEquals(CardStatus.UPDATE_AVAILABLE, CardStatus.of(instance(true, true)));
        assertEquals(CardStatus.NOT_INSTALLED, CardStatus.of(instance(false, false)));
        assertEquals(CardStatus.NOT_INSTALLED, CardStatus.of(instance(false, true)));
    }

    @Test
    public void onlyNotInstalledIsGreyscaleAndLabelsFallBackToEnglish() {
        assertTrue(CardStatus.NOT_INSTALLED.isGreyscale());
        assertFalse(CardStatus.UPDATE_AVAILABLE.isGreyscale());
        assertEquals("Update available", CardStatus.UPDATE_AVAILABLE.label());
    }
}
