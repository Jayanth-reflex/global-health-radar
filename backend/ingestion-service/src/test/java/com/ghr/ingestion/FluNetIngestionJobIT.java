package com.ghr.ingestion;

import com.ghr.ingestion.domain.JobRun;
import com.ghr.ingestion.repo.CountryRepository;
import com.ghr.ingestion.repo.MetricRepository;
import com.ghr.ingestion.source.flunet.FluNetClient;
import com.ghr.ingestion.source.flunet.FluNetIngestionJob;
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
class FluNetIngestionJobIT {

    @Container
    static PostgreSQLContainer<?> db = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", db::getJdbcUrl);
        r.add("spring.datasource.username", db::getUsername);
        r.add("spring.datasource.password", db::getPassword);
    }

    @MockitoBean
    FluNetClient client;

    @Autowired FluNetIngestionJob job;
    @Autowired MetricRepository metrics;
    @Autowired CountryRepository countries;

    @BeforeEach
    void clean() {
        metrics.deleteAll();
        countries.deleteAll();
    }

    @Test
    void ingestsFluNetWeeklyCountsSkippingNullValues() {
        when(client.fetchFluNet()).thenReturn(load("/fixtures/flunet.csv"));

        JobRun result = job.run();

        assertThat(result.getStatus()).isEqualTo("SUCCESS");
        assertThat(result.getRowsUpserted()).isEqualTo(2); // NGA, USA (FRA has blank INF_ALL -> skipped)
        assertThat(metrics.count()).isEqualTo(2);
        assertThat(countries.findByIso3("USA")).isPresent();
    }

    @Test
    void rerunDoesNotDuplicate() {
        when(client.fetchFluNet()).thenReturn(load("/fixtures/flunet.csv"));
        job.run();
        long afterFirst = metrics.count();
        job.run();
        assertThat(metrics.count()).isEqualTo(afterFirst);
    }

    private static String load(String path) {
        try (var in = FluNetIngestionJobIT.class.getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
