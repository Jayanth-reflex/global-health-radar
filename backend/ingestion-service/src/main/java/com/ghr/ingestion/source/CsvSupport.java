package com.ghr.ingestion.source;

import java.util.ArrayList;
import java.util.List;

/** Shared CSV helpers: line splitting, quote-aware field splitting, header lookup, number parsing. */
public final class CsvSupport {

    private CsvSupport() { }

    public static String[] lines(String csv) {
        return csv.split("\\r?\\n");
    }

    public static Double parseDouble(String s) {
        if (s == null || s.isEmpty()) {
            return null;
        }
        try {
            return Double.valueOf(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static int indexOfIgnoreCase(List<String> header, String name) {
        for (int i = 0; i < header.size(); i++) {
            if (header.get(i).trim().equalsIgnoreCase(name)) {
                return i;
            }
        }
        return -1;
    }

    public static int indexOfAny(List<String> header, String... names) {
        for (String n : names) {
            int i = indexOfIgnoreCase(header, n);
            if (i >= 0) {
                return i;
            }
        }
        return -1;
    }

    /** Minimal RFC-4180-style splitter: handles double-quoted fields and escaped quotes. */
    public static List<String> split(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    sb.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (ch == ',' && !inQuotes) {
                out.add(sb.toString());
                sb.setLength(0);
            } else {
                sb.append(ch);
            }
        }
        out.add(sb.toString());
        return out;
    }
}
