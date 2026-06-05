package com.ghr.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;

/** Correlation-id propagation to downstream + cache-header passthrough from downstream. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CorrelationIT extends GatewayITBase {

    @LocalServerPort int port;
    private final RestClient rest = RestClient.create();

    private String url() { return "http://localhost:" + port + "/api/v1/diseases"; }

    @Test
    void generatedCorrelationIdIsEchoedAndPropagated() {
        ResponseEntity<String> resp = rest.get().uri(url()).retrieve().toEntity(String.class);

        String id = resp.getHeaders().getFirst("X-Correlation-Id");
        assertThat(id).isNotBlank();
        assertThat(RECEIVED).hasSize(1);
        assertThat(RECEIVED.get(0).headers().getFirst("X-Correlation-Id")).isEqualTo(id);
    }

    @Test
    void inboundCorrelationIdIsPreserved() {
        ResponseEntity<String> resp = rest.get().uri(url())
                .header("X-Correlation-Id", "trace-abc-123")
                .retrieve().toEntity(String.class);

        assertThat(resp.getHeaders().getFirst("X-Correlation-Id")).isEqualTo("trace-abc-123");
        assertThat(RECEIVED.get(0).headers().getFirst("X-Correlation-Id")).isEqualTo("trace-abc-123");
    }

    @Test
    void downstreamCacheHeadersPassThrough() {
        ResponseEntity<String> resp = rest.get().uri(url()).retrieve().toEntity(String.class);

        assertThat(resp.getHeaders().getCacheControl()).contains("max-age=300");
        assertThat(resp.getHeaders().getETag()).isEqualTo("\"stub-etag\"");
    }
}
