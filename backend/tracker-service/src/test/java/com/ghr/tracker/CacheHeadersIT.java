package com.ghr.tracker;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatusCode;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CacheHeadersIT extends PostgresITBase {

    @LocalServerPort int port;
    @Autowired JdbcClient jdbc;

    private final RestClient rest = RestClient.create();

    private String diseasesUrl() { return "http://localhost:" + port + "/api/v1/diseases"; }

    @BeforeEach
    void seed() {
        // Delete in FK order: metric references disease (singleton container is shared across
        // ITs, so a prior test may have left metric rows). Mirrors the other controller ITs.
        jdbc.sql("delete from epi.metric").update();
        jdbc.sql("delete from epi.disease").update();
        jdbc.sql("insert into epi.disease(slug,name,category) values ('mpox','Mpox','viral')").update();
    }

    @Test
    void publicGetCarriesCacheControlAndEtag() {
        var resp = rest.get().uri(diseasesUrl()).retrieve().toEntity(String.class);

        assertThat(resp.getStatusCode().value()).isEqualTo(200);
        assertThat(resp.getHeaders().getCacheControl()).contains("max-age=300").contains("public");
        assertThat(resp.getHeaders().getETag()).isNotBlank();
    }

    @Test
    void conditionalGetReturns304() {
        String etag = rest.get().uri(diseasesUrl()).retrieve().toEntity(String.class)
                .getHeaders().getETag();

        HttpStatusCode status = rest.get().uri(diseasesUrl())
                .header("If-None-Match", etag)
                .exchange((req, res) -> res.getStatusCode());

        assertThat(status.value()).isEqualTo(304);
    }
}
