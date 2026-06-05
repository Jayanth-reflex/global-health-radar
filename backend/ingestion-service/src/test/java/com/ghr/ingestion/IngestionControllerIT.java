package com.ghr.ingestion;

import com.ghr.ingestion.domain.JobRun;
import com.ghr.ingestion.source.flunet.FluNetIngestionJob;
import com.ghr.ingestion.source.owid.OwidIngestionJob;
import com.ghr.ingestion.source.whodon.WhoDonIngestionJob;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.client.RestClient;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class IngestionControllerIT {

    @Container
    static PostgreSQLContainer<?> db = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", db::getJdbcUrl);
        r.add("spring.datasource.username", db::getUsername);
        r.add("spring.datasource.password", db::getPassword);
    }

    @MockitoBean OwidIngestionJob owidJob;
    @MockitoBean WhoDonIngestionJob whoDonJob;
    @MockitoBean FluNetIngestionJob fluNetJob;

    @LocalServerPort
    int port;

    private final RestClient rest = RestClient.create();

    @Test
    void triggersWhoDonAndReturnsSummary() {
        JobRun jr = new JobRun("who-don", "RUNNING");
        jr.finish("SUCCESS", 3, null);
        when(whoDonJob.run()).thenReturn(jr);

        ResponseEntity<String> resp = rest.post()
                .uri("http://localhost:" + port + "/internal/ingest/who-don")
                .retrieve()
                .toEntity(String.class);

        assertThat(resp.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(resp.getBody()).contains("SUCCESS").contains("who-don");
        verify(whoDonJob).run();
    }

    @Test
    void triggersOwidWithParams() {
        JobRun jr = new JobRun("owid:mpox-cases", "RUNNING");
        jr.finish("SUCCESS", 4, null);
        when(owidJob.run("mpox", "mpox-cases", "cases")).thenReturn(jr);

        ResponseEntity<String> resp = rest.post()
                .uri("http://localhost:" + port + "/internal/ingest/owid?disease=mpox&slug=mpox-cases&metric=cases")
                .retrieve()
                .toEntity(String.class);

        assertThat(resp.getStatusCode().is2xxSuccessful()).isTrue();
        verify(owidJob).run("mpox", "mpox-cases", "cases");
    }
}
