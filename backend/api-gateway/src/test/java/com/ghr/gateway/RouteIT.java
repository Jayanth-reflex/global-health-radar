package com.ghr.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class RouteIT extends GatewayITBase {

    @LocalServerPort int port;

    private final RestClient rest = RestClient.create();

    @Test
    void proxiesApiV1ToTrackerDownstream() {
        ResponseEntity<String> resp = rest.get()
                .uri("http://localhost:" + port + "/api/v1/diseases")
                .retrieve().toEntity(String.class);

        assertThat(resp.getStatusCode().value()).isEqualTo(200);
        assertThat(resp.getBody()).isEqualTo("stub-ok");
        assertThat(RECEIVED).hasSize(1);
        assertThat(RECEIVED.get(0).path()).isEqualTo("/api/v1/diseases");
    }
}
