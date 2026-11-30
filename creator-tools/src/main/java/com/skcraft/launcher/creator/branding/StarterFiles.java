package com.skcraft.launcher.creator.branding;

/** Pure text for the starter files written next to a new launcher. */
public final class StarterFiles {

    private StarterFiles() {
    }

    /** A minimal news page for the launcher's news panel. */
    public static String newsHtml(String displayName) {
        String title = escapeHtml(displayName);
        return "<!DOCTYPE html>\n<html>\n<head>\n<meta charset=\"utf-8\">\n<title>" + title + " News</title>\n"
                + "<style>body { color: #ffffff; font-family: Verdana, sans-serif; margin: 0; padding: 20px; "
                + "font-size: 12pt; }</style>\n</head>\n<body>\n<h2>" + title + "</h2>\n"
                + "<p>Welcome! Edit news.html in the _upload folder to change this page.</p>\n</body>\n</html>\n";
    }

    /** Escapes text for use inside HTML. */
    public static String escapeHtml(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
