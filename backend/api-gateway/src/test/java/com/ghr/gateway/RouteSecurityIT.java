package com.ghr.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;

/** Authorization matrix (no token): public reads open; user data and writes require auth. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class RouteSecurityIT extends GatewayITBase {

    @LocalServerPort int port;
    private final RestClient rest = RestClient.create();

    private int status(org.springframework.http.HttpMethod method, String path) {
        return rest.method(method).uri("http://localhost:" + port + path)
                .exchange((req, res) -> res.getStatusCode()).value();
    }

    @Test
    void publicGetReadsAreOpen() {
        assertThat(status(org.springframework.http.HttpMethod.GET, "/api/v1/diseases")).isEqualTo(200);
        assertThat(status(org.springframework.http.HttpMethod.GET, "/api/v1/outbreaks")).isEqualTo(200);
    }

    @Test
    void actuatorHealthIsOpen() {
        assertThat(status(org.springframework.http.HttpMethod.GET, "/actuator/health")).isEqualTo(200);
    }

    @Test
    void userDataRequiresAuth() {
        assertThat(status(org.springframework.http.HttpMethod.GET, "/api/v1/me/watchlist")).isEqualTo(401);
    }

    @Test
    void writesRequireAuth() {
        // Only GET /api/v1/** is public; non-GET methods fall through to authenticated().
        assertThat(status(org.springframework.http.HttpMethod.POST, "/api/v1/diseases")).isEqualTo(401);
    }
}
