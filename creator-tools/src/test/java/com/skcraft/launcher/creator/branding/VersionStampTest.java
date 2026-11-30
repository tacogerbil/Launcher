package com.skcraft.launcher.creator.branding;

import com.skcraft.launcher.selfupdate.ComparableVersion;
import org.junit.Test;

import java.time.LocalDateTime;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class VersionStampTest {

    @Test
    public void formatsDateBased() {
        assertEquals("2026.11.29.1505", VersionStamp.at(LocalDateTime.of(2026, 11, 29, 15, 5)));
    }

    @Test
    public void newerStampsCompareHigherThanOldVersionsAndEachOther() {
        ComparableVersion old = new ComparableVersion("5.0.0");
        ComparableVersion first = new ComparableVersion(VersionStamp.at(LocalDateTime.of(2026, 1, 9, 9, 5)));
        ComparableVersion second = new ComparableVersion(VersionStamp.at(LocalDateTime.of(2026, 1, 9, 10, 0)));
        ComparableVersion nextMonth = new ComparableVersion(VersionStamp.at(LocalDateTime.of(2026, 2, 1, 0, 1)));
        assertTrue(first.compareTo(old) >= 1);
        assertTrue(second.compareTo(first) >= 1);
        assertTrue(nextMonth.compareTo(second) >= 1);
    }
}
