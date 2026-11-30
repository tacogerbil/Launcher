package com.skcraft.launcher.creator.branding;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;

/** Something a jar (or other file) can be read from, more than once. */
public interface JarSource {

    /** Opens a fresh stream; the caller closes it. */
    InputStream open() throws IOException;

    /** A resource on the classpath. */
    static JarSource classpath(final String resource) {
        return () -> {
            InputStream in = JarSource.class.getResourceAsStream(resource);
            if (in == null) {
                throw new IOException("Missing bundled resource " + resource);
            }
            return in;
        };
    }

    /** A file on disk. */
    static JarSource file(final File file) {
        return () -> new FileInputStream(file);
    }
}
