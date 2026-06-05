package com.ghr.tracker;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class HealthCheckIT extends PostgresITBase {

    @LocalServerPort
    int port;

    private final RestClient rest = RestClient.create();

    @Test
    void healthEndpointReportsUp() {
        ResponseEntity<String> resp = rest.get()
                .uri("http://localhost:" + port + "/actuator/health")
                .retrieve()
                .toEntity(String.class);
        assertThat(resp.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(resp.getBody()).contains("UP");
    }

    @Test
    void responseCarriesCorrelationId() {
        ResponseEntity<String> resp = rest.get()
                .uri("http://localhost:" + port + "/actuator/health")
                .retrieve()
                .toEntity(String.class);
        assertThat(resp.getHeaders().getFirst("X-Correlation-Id")).isNotBlank();
    }

    @Test
    void prometheusMetricsAreExposed() {
        ResponseEntity<String> resp = rest.get()
                .uri("http://localhost:" + port + "/actuator/prometheus")
                .retrieve()
                .toEntity(String.class);
        assertThat(resp.getStatusCode().value()).isEqualTo(200);
        assertThat(resp.getBody()).contains("jvm_");
    }
}
