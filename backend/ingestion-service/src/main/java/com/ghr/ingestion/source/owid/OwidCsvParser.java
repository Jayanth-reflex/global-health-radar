package com.ghr.ingestion.source.owid;

import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Parses an Our World in Data "grapher" CSV (columns: Entity, Code, Day/Date, &lt;value&gt;).
 * Quote-aware so entity names containing commas do not shift columns.
 */
@Component
public class OwidCsvParser {

    public record OwidRow(String entity, String code, LocalDate day, Double value) { }

    public List<OwidRow> parse(String csv) {
        List<OwidRow> rows = new ArrayList<>();
        if (csv == null || csv.isBlank()) {
            return rows;
        }
        String[] lines = csv.split("\\r?\\n");
        List<String> header = splitCsvLine(lines[0]);
        int entityIdx = indexOfIgnoreCase(header, "Entity");
        int codeIdx = indexOfIgnoreCase(header, "Code");
        int dayIdx = indexOfAny(header, "Day", "Date");
        int valueIdx = header.size() - 1;
        if (codeIdx < 0 || dayIdx < 0) {
            throw new IllegalArgumentException("OWID CSV missing required Code/Day columns");
        }
        for (int i = 1; i < lines.length; i++) {
            if (lines[i].isBlank()) {
                continue;
            }
            List<String> f = splitCsvLine(lines[i]);
            if (f.size() <= valueIdx || f.size() <= dayIdx || f.size() <= codeIdx) {
                continue;
            }
            String day = f.get(dayIdx).trim();
            if (day.isEmpty()) {
                continue;
            }
            String code = f.get(codeIdx).trim();
            String entity = entityIdx >= 0 ? f.get(entityIdx).trim() : null;
            rows.add(new OwidRow(entity, code, LocalDate.parse(day), parseDouble(f.get(valueIdx).trim())));
        }
        return rows;
    }

    private static Double parseDouble(String s) {
        if (s == null || s.isEmpty()) {
            return null;
        }
        try {
            return Double.valueOf(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static int indexOfIgnoreCase(List<String> header, String name) {
        for (int i = 0; i < header.size(); i++) {
            if (header.get(i).trim().equalsIgnoreCase(name)) {
                return i;
            }
        }
        return -1;
    }

    private static int indexOfAny(List<String> header, String... names) {
        for (String n : names) {
            int i = indexOfIgnoreCase(header, n);
            if (i >= 0) {
                return i;
            }
        }
        return -1;
    }

    /** Minimal RFC-4180-style splitter: handles double-quoted fields and escaped quotes. */
    static List<String> splitCsvLine(String line) {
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
