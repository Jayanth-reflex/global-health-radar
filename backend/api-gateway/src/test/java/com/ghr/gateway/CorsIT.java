package com.ghr.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;

/** CORS lockdown: only the configured origin is allowed; others get no ACAO header. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CorsIT extends GatewayITBase {

    static final String ALLOWED = "https://app.example.com";

    @DynamicPropertySource
    static void corsOrigins(DynamicPropertyRegistry registry) {
        registry.add("ghr.gateway.cors.allowed-origins", () -> ALLOWED);
    }

    @LocalServerPort int port;
    private final RestClient rest = RestClient.create();

    private String preflightAcao(String origin) {
        return rest.method(HttpMethod.OPTIONS)
                .uri("http://localhost:" + port + "/api/v1/diseases")
                .header(HttpHeaders.ORIGIN, origin)
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                .exchange((req, res) -> res.getHeaders().getAccessControlAllowOrigin());
    }

    @Test
    void allowedOriginIsEchoed() {
        assertThat(preflightAcao(ALLOWED)).isEqualTo(ALLOWED);
    }

    @Test
    void disallowedOriginGetsNoAcao() {
        assertThat(preflightAcao("https://evil.example.com")).isNull();
    }
}
