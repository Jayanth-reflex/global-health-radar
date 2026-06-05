package com.ghr.ingestion;

import com.ghr.ingestion.domain.JobRun;
import com.ghr.ingestion.repo.OutboxRepository;
import com.ghr.ingestion.repo.OutbreakAlertRepository;
import com.ghr.ingestion.source.whodon.WhoDonClient;
import com.ghr.ingestion.source.whodon.WhoDonIngestionJob;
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
class WhoDonIngestionJobIT {

    @Container
    static PostgreSQLContainer<?> db = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", db::getJdbcUrl);
        r.add("spring.datasource.username", db::getUsername);
        r.add("spring.datasource.password", db::getPassword);
    }

    @MockitoBean
    WhoDonClient client;

    @Autowired WhoDonIngestionJob job;
    @Autowired OutbreakAlertRepository alerts;
    @Autowired OutboxRepository outbox;

    @BeforeEach
    void clean() {
        outbox.deleteAll();
        alerts.deleteAll();
    }

    @Test
    void ingestsAlertsAndWritesOutboxPerNewAlert() {
        when(client.fetchDiseaseOutbreakNews()).thenReturn(load("/fixtures/who-don.json"));

        JobRun result = job.run();

        assertThat(result.getStatus()).isEqualTo("SUCCESS");
        assertThat(result.getRowsUpserted()).isEqualTo(2);
        assertThat(alerts.count()).isEqualTo(2);
        assertThat(outbox.count()).isEqualTo(2);
        assertThat(alerts.findByDonId("DON470")).isPresent();
        assertThat(outbox.findByProcessedAtIsNullOrderByCreatedAtAsc()).hasSize(2);
    }

    @Test
    void rerunCreatesNoDuplicateAlertsOrOutbox() {
        when(client.fetchDiseaseOutbreakNews()).thenReturn(load("/fixtures/who-don.json"));

        job.run();
        job.run();

        assertThat(alerts.count()).isEqualTo(2);
        assertThat(outbox.count()).isEqualTo(2); // no new outbox when no new alerts
    }

    private static String load(String path) {
        try (var in = WhoDonIngestionJobIT.class.getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
