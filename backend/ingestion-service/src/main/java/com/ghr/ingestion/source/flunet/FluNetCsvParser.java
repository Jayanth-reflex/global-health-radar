package com.ghr.ingestion.source.flunet;

import com.ghr.ingestion.source.CsvSupport;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Parses a WHO FluNet CSV: locates COUNTRY_CODE (ISO-3), ISO_WEEKSTARTDATE, and INF_ALL by
 * header name so extra/reordered columns don't matter.
 */
@Component
public class FluNetCsvParser {

    public record FluNetRow(String iso3, LocalDate weekStart, Double value) { }

    public List<FluNetRow> parse(String csv) {
        List<FluNetRow> rows = new ArrayList<>();
        if (csv == null || csv.isBlank()) {
            return rows;
        }
        String[] lines = CsvSupport.lines(csv);
        List<String> header = CsvSupport.split(lines[0]);
        int codeIdx = CsvSupport.indexOfAny(header, "COUNTRY_CODE", "Code");
        int dateIdx = CsvSupport.indexOfAny(header, "ISO_WEEKSTARTDATE", "WEEKSTARTDATE", "Date");
        int valueIdx = CsvSupport.indexOfAny(header, "INF_ALL");
        if (codeIdx < 0 || dateIdx < 0 || valueIdx < 0) {
            throw new IllegalArgumentException("FluNet CSV missing COUNTRY_CODE/ISO_WEEKSTARTDATE/INF_ALL");
        }
        int maxIdx = Math.max(valueIdx, Math.max(codeIdx, dateIdx));
        for (int i = 1; i < lines.length; i++) {
            if (lines[i].isBlank()) {
                continue;
            }
            List<String> f = CsvSupport.split(lines[i]);
            if (f.size() <= maxIdx) {
                continue;
            }
            String date = f.get(dateIdx).trim();
            if (date.isEmpty()) {
                continue;
            }
            rows.add(new FluNetRow(f.get(codeIdx).trim(), LocalDate.parse(date),
                    CsvSupport.parseDouble(f.get(valueIdx).trim())));
        }
        return rows;
    }
}
