package com.ghr.tracker;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CacheMaintenanceControllerIT extends PostgresITBase {

    @LocalServerPort int port;

    private final RestClient rest = RestClient.create();

    @Test
    void evictTriggerReturns204() {
        ResponseEntity<Void> resp = rest.post()
                .uri("http://localhost:" + port + "/internal/cache/evict")
                .retrieve().toBodilessEntity();
        assertThat(resp.getStatusCode().value()).isEqualTo(204);
    }
}
