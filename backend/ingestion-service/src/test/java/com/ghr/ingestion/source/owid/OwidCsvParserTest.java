package com.ghr.ingestion.source.owid;

import com.ghr.ingestion.source.owid.OwidCsvParser.OwidRow;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class OwidCsvParserTest {

    private final OwidCsvParser parser = new OwidCsvParser();

    @Test
    void parsesAllRowsWithCorrectMapping() {
        List<OwidRow> rows = parser.parse(load("/fixtures/owid-mpox.csv"));

        assertThat(rows).hasSize(4);

        OwidRow us = rows.stream().filter(r -> r.code().equals("USA")).findFirst().orElseThrow();
        assertThat(us.value()).isEqualTo(10.0);
        assertThat(us.day()).isEqualTo(LocalDate.of(2024, 8, 1));

        // Quoted entity containing a comma must not shift the Code/value columns
        OwidRow bes = rows.stream().filter(r -> r.code().equals("BES")).findFirst().orElseThrow();
        assertThat(bes.entity()).isEqualTo("Bonaire, Sint Eustatius and Saba");
        assertThat(bes.value()).isEqualTo(2.0);

        // OWID aggregate codes (e.g. World) are preserved for the job layer to map
        assertThat(rows.stream().anyMatch(r -> r.code().equals("OWID_WRL"))).isTrue();
    }

    @Test
    void emptyInputYieldsNoRows() {
        assertThat(parser.parse("")).isEmpty();
        assertThat(parser.parse(null)).isEmpty();
    }

    private static String load(String path) {
        try (var in = OwidCsvParserTest.class.getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
