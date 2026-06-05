package com.ghr.ingestion;

import com.ghr.ingestion.domain.JobRun;
import com.ghr.ingestion.repo.CountryRepository;
import com.ghr.ingestion.repo.MetricRepository;
import com.ghr.ingestion.source.owid.OwidClient;
import com.ghr.ingestion.source.owid.OwidIngestionJob;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@SpringBootTest
@Testcontainers
class OwidIngestionJobIT {

    @Container
    static PostgreSQLContainer<?> db = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", db::getJdbcUrl);
        r.add("spring.datasource.username", db::getUsername);
        r.add("spring.datasource.password", db::getPassword);
    }

    @MockitoBean
    OwidClient owidClient;

    @Autowired OwidIngestionJob job;
    @Autowired MetricRepository metrics;
    @Autowired CountryRepository countries;

    @BeforeEach
    void clean() {
        metrics.deleteAll();
        countries.deleteAll();
    }

    @Test
    void ingestsOwidCsvIntoMetricsAndAutocreatesCountries() {
        when(owidClient.fetchCsv("mpox-cases")).thenReturn(load("/fixtures/owid-mpox.csv"));

        JobRun result = job.run("mpox", "mpox-cases", "cases");

        assertThat(result.getStatus()).isEqualTo("SUCCESS");
        assertThat(result.getRowsUpserted()).isGreaterThanOrEqualTo(4); // USA, BES, NGA + World (global)
        assertThat(metrics.count()).isGreaterThanOrEqualTo(4);
        assertThat(countries.findByIso3("USA")).isPresent();
        assertThat(metrics.findAll().stream().anyMatch(m -> m.getCountryId() == null)).isTrue();
    }

    @Test
    void rerunDoesNotDuplicate() {
        when(owidClient.fetchCsv("mpox-cases")).thenReturn(load("/fixtures/owid-mpox.csv"));

        job.run("mpox", "mpox-cases", "cases");
        long afterFirst = metrics.count();
        job.run("mpox", "mpox-cases", "cases");

        assertThat(metrics.count()).isEqualTo(afterFirst);
    }

    @Test
    void fetchFailureRecordsFailedJobGracefully() {
        when(owidClient.fetchCsv("boom")).thenThrow(new RuntimeException("upstream down"));

        JobRun result = job.run("mpox", "boom", "cases");

        assertThat(result.getStatus()).isEqualTo("FAILED");
        assertThat(result.getError()).isNotNull();
    }

    private static String load(String path) {
        try (var in = OwidIngestionJobIT.class.getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
