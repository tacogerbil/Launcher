package com.skcraft.launcher.creator.importer;

/**
 * Thrown when a pack cannot be imported; the message is meant to be shown to the user.
 */
public class ImportException extends Exception {

    public ImportException(String message) {
        super(message);
    }

    public ImportException(String message, Throwable cause) {
        super(message, cause);
    }
}
