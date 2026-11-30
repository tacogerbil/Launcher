package com.skcraft.launcher.creator.branding;

import java.io.File;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Pure URL derivation: where files on the owner's disk appear on the public site. */
public final class BrandingUrls {

    private BrandingUrls() {
    }

    /**
     * Maps a file under the web root to its public URL.
     *
     * @return the URL without a trailing slash
     * @throws BrandingException if the file is outside the web root or the site URL is blank
     */
    public static String publicUrl(String siteUrl, File webRoot, File file) throws BrandingException {
        String site = trimSlashes(siteUrl);
        if (site.isEmpty()) {
            throw new BrandingException("The site URL is empty. Set it in Launcher Settings.");
        }
        Path root = webRoot.toPath().toAbsolutePath().normalize();
        Path target = file.toPath().toAbsolutePath().normalize();
        if (!target.startsWith(root)) {
            throw new BrandingException(file + " is not inside the web root " + root
                    + ". Set the upload URL by hand in Launcher Settings.");
        }
        List<String> parts = new ArrayList<>();
        for (Path part : root.relativize(target)) {
            parts.add(part.toString());
        }
        return parts.isEmpty() ? site : site + "/" + encode(parts);
    }

    /** Picks the profile's own upload URL if set, otherwise derives it from the _upload folder. */
    public static String uploadUrl(BrandingProfile profile, BrandingSettings settings, File uploadDir)
            throws BrandingException {
        String own = profile.getUploadUrl() == null ? "" : profile.getUploadUrl().trim();
        if (!own.isEmpty()) {
            return trimSlashes(own);
        }
        return publicUrl(settings.getSiteUrl(), new File(settings.getWebRoot()), uploadDir);
    }

    /** Returns scheme and host (and port) of a URL, e.g. "https://example.com", or "" if it can't be parsed. */
    public static String siteOf(String url) {
        try {
            URI uri = new URI(url.trim());
            if (uri.getScheme() == null || uri.getAuthority() == null) {
                return "";
            }
            return uri.getScheme() + "://" + uri.getAuthority();
        } catch (URISyntaxException e) {
            return "";
        }
    }

    private static String encode(List<String> parts) throws BrandingException {
        StringBuilder out = new StringBuilder();
        for (String part : parts) {
            try {
                String raw = new URI(null, null, "/" + part, null).getRawPath();
                out.append(out.length() == 0 ? raw.substring(1) : raw);
            } catch (URISyntaxException e) {
                throw new BrandingException("Cannot turn '" + part + "' into a URL", e);
            }
        }
        return out.toString();
    }

    private static String trimSlashes(String text) {
        return text == null ? "" : text.trim().replaceAll("/+$", "");
    }
}
