package com.skcraft.launcher.creator.branding;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Generates date-based launcher versions such as {@code 2026.11.29.1505}. */
public final class VersionStamp {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy.MM.dd.HHmm");

    private VersionStamp() {
    }

    /** Formats a moment in time as a version string. Newer moments compare higher with {@code ComparableVersion}. */
    public static String at(LocalDateTime time) {
        return FORMAT.format(time);
    }
}
