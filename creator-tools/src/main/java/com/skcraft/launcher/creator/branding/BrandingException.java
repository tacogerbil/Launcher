package com.skcraft.launcher.creator.branding;

/** Thrown when launcher branding input is invalid or a build step fails. The message is meant for the owner. */
public class BrandingException extends Exception {

    public BrandingException(String message) {
        super(message);
    }

    public BrandingException(String message, Throwable cause) {
        super(message, cause);
    }
}
