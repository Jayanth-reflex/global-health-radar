package com.ghr.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Edge rate limiting: capacity 3, no refill — a burst of 5 yields 3x200 then 2x429. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class RateLimitIT extends GatewayITBase {

    @DynamicPropertySource
    static void tightLimit(DynamicPropertyRegistry registry) {
        registry.add("ghr.gateway.rate-limit.capacity", () -> "3");
        registry.add("ghr.gateway.rate-limit.refill-per-second", () -> "0");
    }

    @LocalServerPort int port;
    private final RestClient rest = RestClient.create();

    @Test
    void burstBeyondCapacityIsThrottled() {
        List<Integer> statuses = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            statuses.add(rest.get().uri("http://localhost:" + port + "/api/v1/diseases")
                    .exchange((req, res) -> res.getStatusCode().value()));
        }
        assertThat(statuses).containsExactly(200, 200, 200, 429, 429);
    }
}
