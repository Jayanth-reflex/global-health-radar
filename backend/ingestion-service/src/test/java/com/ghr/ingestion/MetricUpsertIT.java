package com.ghr.ingestion;

import com.ghr.ingestion.domain.Country;
import com.ghr.ingestion.domain.Disease;
import com.ghr.ingestion.repo.CountryRepository;
import com.ghr.ingestion.repo.DiseaseRepository;
import com.ghr.ingestion.repo.MetricRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Testcontainers
class MetricUpsertIT {

    @Container
    static PostgreSQLContainer<?> db = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", db::getJdbcUrl);
        r.add("spring.datasource.username", db::getUsername);
        r.add("spring.datasource.password", db::getPassword);
    }

    @Autowired DiseaseRepository diseases;
    @Autowired CountryRepository countries;
    @Autowired MetricRepository metrics;

    @BeforeEach
    void clean() {
        metrics.deleteAll();
        diseases.deleteAll();
        countries.deleteAll();
    }

    @Test
    void upsertIsIdempotentOnNaturalKey() {
        Disease d = diseases.save(new Disease("mpox", "Mpox", "viral"));
        Country c = countries.save(new Country("USA", "US", "United States"));
        LocalDate date = LocalDate.of(2026, 1, 1);

        metrics.upsert(d.getId(), c.getId(), date, "cases", 10.0, null, "owid");
        metrics.upsert(d.getId(), c.getId(), date, "cases", 25.0, null, "owid");

        assertThat(metrics.count()).isEqualTo(1);
        assertThat(metrics.findAll().get(0).getValue()).isEqualTo(25.0);
    }

    @Test
    void upsertDedupesGlobalRowsWithNullCountry() {
        Disease d = diseases.save(new Disease("cholera", "Cholera", "bacterial"));
        LocalDate date = LocalDate.of(2026, 2, 1);

        metrics.upsert(d.getId(), null, date, "cases", 5.0, null, "who");
        metrics.upsert(d.getId(), null, date, "cases", 8.0, null, "who");

        assertThat(metrics.count()).isEqualTo(1);
        assertThat(metrics.findAll().get(0).getValue()).isEqualTo(8.0);
    }
}
