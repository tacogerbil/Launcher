package com.skcraft.launcher.creator.branding;

import lombok.Value;

/** The unbranded files that "Build Launcher" starts from. */
@Value
public class Templates {

    private static final String BASE = "/com/skcraft/launcher/creator/templates/";

    JarSource launcherJar;
    JarSource bootstrapJar;
    JarSource packagesPhp;

    /** The templates bundled inside Creator Tools, with the launcher jar of the given style. */
    public static Templates bundled(LauncherStyle style) {
        return new Templates(JarSource.classpath(BASE + style.getTemplateResource()),
                JarSource.classpath(BASE + "bootstrap-template.bin"),
                JarSource.classpath(BASE + "packages.php"));
    }

    /** The generic Windows launcher stub (launch4j exe) used by Java-included packages. */
    public static JarSource bundledWindowsStub() {
        return JarSource.classpath(BASE + "launcher-stub.bin");
    }
}
