package com.ghr.tracker;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ApiDocsIT extends PostgresITBase {

    @LocalServerPort int port;

    private final RestClient rest = RestClient.create();

    @Test
    void openApiDocumentListsPublicEndpoints() {
        ResponseEntity<String> resp = rest.get()
                .uri("http://localhost:" + port + "/v3/api-docs")
                .retrieve().toEntity(String.class);

        assertThat(resp.getStatusCode().value()).isEqualTo(200);
        assertThat(resp.getBody())
                .contains("Global Health Radar")
                .contains("/api/v1/diseases")
                .contains("/api/v1/map")
                .contains("/api/v1/trends")
                .contains("/api/v1/outbreaks");
    }
}
