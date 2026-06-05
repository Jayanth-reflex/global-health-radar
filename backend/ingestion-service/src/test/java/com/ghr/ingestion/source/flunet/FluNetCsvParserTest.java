package com.ghr.ingestion.source.flunet;

import com.ghr.ingestion.source.flunet.FluNetCsvParser.FluNetRow;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class FluNetCsvParserTest {

    private final FluNetCsvParser parser = new FluNetCsvParser();

    @Test
    void parsesRowsLocatingColumnsByHeader() {
        List<FluNetRow> rows = parser.parse(load("/fixtures/flunet.csv"));

        assertThat(rows).hasSize(3);

        FluNetRow us = rows.stream().filter(r -> r.iso3().equals("USA")).findFirst().orElseThrow();
        assertThat(us.value()).isEqualTo(120.0);
        assertThat(us.weekStart()).isEqualTo(LocalDate.of(2024, 7, 22));

        // Blank INF_ALL -> null value (the job skips these)
        FluNetRow fr = rows.stream().filter(r -> r.iso3().equals("FRA")).findFirst().orElseThrow();
        assertThat(fr.value()).isNull();
    }

    private static String load(String path) {
        try (var in = FluNetCsvParserTest.class.getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
