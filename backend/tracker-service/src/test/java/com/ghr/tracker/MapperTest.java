package com.ghr.tracker;

import com.ghr.tracker.domain.Country;
import com.ghr.tracker.domain.Disease;
import com.ghr.tracker.domain.OutbreakAlert;
import com.ghr.tracker.web.dto.CountryDto;
import com.ghr.tracker.web.dto.DiseaseDto;
import com.ghr.tracker.web.dto.OutbreakDto;
import com.ghr.tracker.web.mapper.CountryMapper;
import com.ghr.tracker.web.mapper.DiseaseMapper;
import com.ghr.tracker.web.mapper.OutbreakMapper;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

/** Unit tests for the MapStruct entity -> DTO mappers (no Spring context). */
class MapperTest {

    private final DiseaseMapper diseaseMapper = Mappers.getMapper(DiseaseMapper.class);
    private final CountryMapper countryMapper = Mappers.getMapper(CountryMapper.class);
    private final OutbreakMapper outbreakMapper = Mappers.getMapper(OutbreakMapper.class);

    @Test
    void mapsDiseaseAllFields() {
        Disease d = new Disease(1L, "mpox", "Mpox", "viral", "Monkeypox virus disease.");
        DiseaseDto dto = diseaseMapper.toDto(d);
        assertThat(dto).isEqualTo(new DiseaseDto("mpox", "Mpox", "viral", "Monkeypox virus disease."));
    }

    @Test
    void mapsCountryAllFields() {
        Country c = new Country(5L, "USA", "US", "United States", "Americas", "AMR", 331_000_000L);
        CountryDto dto = countryMapper.toDto(c);
        assertThat(dto).isEqualTo(
                new CountryDto("USA", "US", "United States", "Americas", "AMR", 331_000_000L));
    }

    @Test
    void mapsOutbreakAllFields() {
        OffsetDateTime published = OffsetDateTime.of(2024, 8, 14, 0, 0, 0, 0, ZoneOffset.UTC);
        OutbreakAlert a = new OutbreakAlert(9L, "DON470", "Mpox - African Region",
                "Cases reported.", "mpox", "AFR", "https://who.int/470", published);
        OutbreakDto dto = outbreakMapper.toDto(a);
        assertThat(dto).isEqualTo(new OutbreakDto(9L, "DON470", "Mpox - African Region",
                "Cases reported.", "mpox", "AFR", "https://who.int/470", published));
    }
}
