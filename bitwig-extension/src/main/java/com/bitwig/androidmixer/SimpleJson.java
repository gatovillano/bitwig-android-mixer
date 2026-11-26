package com.bitwig.androidmixer;

import java.util.HashMap;
import java.util.Map;

/**
 * Minimal JSON escaping and flat object parsing utilities.
 */
public final class SimpleJson {
    private SimpleJson() {}

    public static String escape(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder(s.length() + 8);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }

    public static String quote(String s) {
        return "\"" + escape(s) + "\"";
    }

    /**
     * Parses a flat JSON object (e.g. {"type":"track_volume","track":0,"value":0.75})
     * into string values keyed by field name.
     */
    public static Map<String, String> parseFlatObject(String json) {
        Map<String, String> map = new HashMap<>();
        if (json == null) return map;
        String trimmed = json.trim();
        if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) {
            return map;
        }
        int i = 1;
        int n = trimmed.length() - 1;
        while (i < n) {
            i = skipWhitespace(trimmed, i, n);
            if (i >= n) break;
            if (trimmed.charAt(i) == ',') {
                i++;
                continue;
            }
            if (trimmed.charAt(i) != '"') break;
            int keyEnd = findStringEnd(trimmed, i + 1, n);
            if (keyEnd == -1) break;
            String key = unescape(trimmed.substring(i + 1, keyEnd));
            i = skipWhitespace(trimmed, keyEnd + 1, n);
            if (i >= n || trimmed.charAt(i) != ':') break;
            i = skipWhitespace(trimmed, i + 1, n);
            if (i >= n) break;

            if (trimmed.charAt(i) == '"') {
                int valEnd = findStringEnd(trimmed, i + 1, n);
                if (valEnd == -1) break;
                map.put(key, unescape(trimmed.substring(i + 1, valEnd)));
                i = valEnd + 1;
            } else {
                int start = i;
                while (i < n && trimmed.charAt(i) != ',' && trimmed.charAt(i) != '}') {
                    i++;
                }
                map.put(key, trimmed.substring(start, i).trim());
            }
        }
        return map;
    }

    private static int skipWhitespace(String s, int i, int n) {
        while (i < n && Character.isWhitespace(s.charAt(i))) {
            i++;
        }
        return i;
    }

    private static int findStringEnd(String s, int i, int n) {
        while (i < n) {
            char c = s.charAt(i);
            if (c == '\\') {
                i += 2;
            } else if (c == '"') {
                return i;
            } else {
                i++;
            }
        }
        return -1;
    }

    private static String unescape(String s) {
        return s.replace("\\\"", "\"")
                .replace("\\\\", "\\")
                .replace("\\n", "\n")
                .replace("\\r", "\r")
                .replace("\\t", "\t");
    }
}
