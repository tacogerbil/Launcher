package com.skcraft.launcher.creator.branding;

import lombok.Value;

import java.io.File;

/** The files and links built for one edition. */
@Value
public class EditionResult {

    Edition edition;
    File launcherJar;
    File bootstrapJar;
    String launcherUrl;
    String bootstrapUrl;
}
