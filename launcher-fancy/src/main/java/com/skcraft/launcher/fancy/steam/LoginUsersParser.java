package com.skcraft.launcher.fancy.steam;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure parser for Steam's text VDF {@code config/loginusers.vdf} to locate the most recent user's
 * 32-bit account ID ({@code SteamID64 - 76561197960265728}).
 */
public final class LoginUsersParser {

    /** Offset separating SteamID64 values from 32-bit userdata folder account IDs. */
    public static final long STEAM_ID_64_OFFSET = 76561197960265728L;

    private LoginUsersParser() {
    }

    /** Converts a SteamID64 to the 32-bit account ID used under {@code userdata/<accountId>}. */
    public static long steamId64ToAccountId(long steamId64) {
        if (steamId64 <= STEAM_ID_64_OFFSET) {
            throw new IllegalArgumentException("Not a valid SteamID64: " + steamId64);
        }
        return steamId64 - STEAM_ID_64_OFFSET;
    }

    /**
     * Parses {@code loginusers.vdf} text and returns the account ID of the user whose
     * {@code MostRecent} field is {@code "1"}, or {@code null} if none is found.
     */
    public static String findMostRecentAccountId(String vdfText) {
        if (vdfText == null || vdfText.isEmpty()) {
            return null;
        }
        List<String> tokens = tokenize(vdfText);
        int i = 0;
        while (i + 1 < tokens.size()) {
            String token = tokens.get(i);
            if ("users".equalsIgnoreCase(token) && "{".equals(tokens.get(i + 1))) {
                return parseUsersBlock(tokens, i + 2);
            }
            i++;
        }
        return null;
    }

    private static String parseUsersBlock(List<String> tokens, int start) {
        int i = start;
        while (i < tokens.size()) {
            String key = tokens.get(i++);
            if ("}".equals(key)) {
                return null;
            }
            if (i >= tokens.size()) {
                return null;
            }
            String next = tokens.get(i++);
            if ("{".equals(next)) {
                BlockResult result = inspectUserBlock(tokens, i);
                if (result.mostRecent) {
                    String accountId = parseAccountId(key);
                    if (accountId != null) {
                        return accountId;
                    }
                }
                i = result.nextIndex;
            }
        }
        return null;
    }

    private static BlockResult inspectUserBlock(List<String> tokens, int start) {
        int i = start;
        boolean mostRecent = false;
        while (i < tokens.size()) {
            String key = tokens.get(i++);
            if ("}".equals(key)) {
                return new BlockResult(mostRecent, i);
            }
            if (i >= tokens.size()) {
                return new BlockResult(mostRecent, i);
            }
            String value = tokens.get(i++);
            if ("{".equals(value)) {
                i = skipNestedBlock(tokens, i);
            } else if ("MostRecent".equalsIgnoreCase(key) && "1".equals(value)) {
                mostRecent = true;
            }
        }
        return new BlockResult(mostRecent, i);
    }

    private static int skipNestedBlock(List<String> tokens, int start) {
        int depth = 1;
        int i = start;
        while (i < tokens.size() && depth > 0) {
            String token = tokens.get(i++);
            if ("{".equals(token)) {
                depth++;
            } else if ("}".equals(token)) {
                depth--;
            }
        }
        return i;
    }

    private static String parseAccountId(String steamId64Text) {
        try {
            long id64 = Long.parseLong(steamId64Text.trim());
            return id64 > STEAM_ID_64_OFFSET ? Long.toString(id64 - STEAM_ID_64_OFFSET) : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    static List<String> tokenize(String text) {
        List<String> out = new ArrayList<>();
        int i = 0;
        int n = text.length();
        while (i < n) {
            char ch = text.charAt(i);
            if (Character.isWhitespace(ch)) {
                i++;
            } else if (ch == '/' && i + 1 < n && text.charAt(i + 1) == '/') {
                i = skipLine(text, i + 2);
            } else if (ch == '{' || ch == '}') {
                out.add(String.valueOf(ch));
                i++;
            } else if (ch == '"') {
                StringBuilder sb = new StringBuilder();
                i = readQuoted(text, i + 1, sb);
                out.add(sb.toString());
            } else {
                int start = i;
                while (i < n && !Character.isWhitespace(text.charAt(i))
                        && text.charAt(i) != '{' && text.charAt(i) != '}') {
                    i++;
                }
                out.add(text.substring(start, i));
            }
        }
        return out;
    }

    private static int skipLine(String text, int i) {
        while (i < text.length() && text.charAt(i) != '\n') {
            i++;
        }
        return i;
    }

    private static int readQuoted(String text, int i, StringBuilder out) {
        while (i < text.length()) {
            char ch = text.charAt(i++);
            if (ch == '\\' && i < text.length()) {
                out.append(text.charAt(i++));
            } else if (ch == '"') {
                return i;
            } else {
                out.append(ch);
            }
        }
        return i;
    }

    private static final class BlockResult {
        final boolean mostRecent;
        final int nextIndex;

        BlockResult(boolean mostRecent, int nextIndex) {
            this.mostRecent = mostRecent;
            this.nextIndex = nextIndex;
        }
    }
}
