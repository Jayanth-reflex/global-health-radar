package com.ghr.ingestion.source.owid;

import com.ghr.ingestion.source.CsvSupport;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Parses an Our World in Data "grapher" CSV (columns: Entity, Code, Day/Date, &lt;value&gt;).
 * Quote-aware (via {@link CsvSupport}) so entity names containing commas do not shift columns.
 */
@Component
public class OwidCsvParser {

    public record OwidRow(String entity, String code, LocalDate day, Double value) { }

    public List<OwidRow> parse(String csv) {
        List<OwidRow> rows = new ArrayList<>();
        if (csv == null || csv.isBlank()) {
            return rows;
        }
        String[] lines = CsvSupport.lines(csv);
        List<String> header = CsvSupport.split(lines[0]);
        int entityIdx = CsvSupport.indexOfIgnoreCase(header, "Entity");
        int codeIdx = CsvSupport.indexOfIgnoreCase(header, "Code");
        int dayIdx = CsvSupport.indexOfAny(header, "Day", "Date");
        int valueIdx = header.size() - 1;
        if (codeIdx < 0 || dayIdx < 0) {
            throw new IllegalArgumentException("OWID CSV missing required Code/Day columns");
        }
        for (int i = 1; i < lines.length; i++) {
            if (lines[i].isBlank()) {
                continue;
            }
            List<String> f = CsvSupport.split(lines[i]);
            if (f.size() <= valueIdx || f.size() <= dayIdx || f.size() <= codeIdx) {
                continue;
            }
            String day = f.get(dayIdx).trim();
            if (day.isEmpty()) {
                continue;
            }
            String code = f.get(codeIdx).trim();
            String entity = entityIdx >= 0 ? f.get(entityIdx).trim() : null;
            rows.add(new OwidRow(entity, code, LocalDate.parse(day), CsvSupport.parseDouble(f.get(valueIdx).trim())));
        }
        return rows;
    }
}
