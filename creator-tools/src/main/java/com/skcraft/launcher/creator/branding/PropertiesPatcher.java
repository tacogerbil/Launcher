package com.skcraft.launcher.creator.branding;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Pure text edits on {@code .properties} files that keep comments, ordering and untouched lines intact. */
public final class PropertiesPatcher {

    private PropertiesPatcher() {
    }

    /**
     * Sets keys in properties text. A key that is already present has its line replaced; a missing key is appended.
     * Values are written with Latin-1 safe escapes, as the launcher reads these files as ISO-8859-1.
     */
    public static String setValues(String text, Map<String, String> values) {
        String result = text;
        for (Map.Entry<String, String> entry : values.entrySet()) {
            result = setValue(result, entry.getKey(), entry.getValue());
        }
        return result;
    }

    private static String setValue(String text, String key, String value) {
        Pattern line = Pattern.compile("^[ \\t]*" + Pattern.quote(key) + "[ \\t]*[=:].*$", Pattern.MULTILINE);
        String replacement = Matcher.quoteReplacement(key + "=" + escapeValue(value));
        Matcher matcher = line.matcher(text);
        if (matcher.find()) {
            return matcher.replaceFirst(replacement);
        }
        String separator = text.isEmpty() || text.endsWith("\n") ? "" : "\n";
        return text + separator + key + "=" + escapeValue(value) + "\n";
    }

    /** Escapes a value for a properties file: backslashes, leading spaces and non-ASCII characters. */
    public static String escapeValue(String value) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '\\') {
                out.append("\\\\");
            } else if (c == ' ' && i == 0) {
                out.append("\\ ");
            } else if (c > 126) {
                out.append(String.format("\\u%04X", (int) c));
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }
}
