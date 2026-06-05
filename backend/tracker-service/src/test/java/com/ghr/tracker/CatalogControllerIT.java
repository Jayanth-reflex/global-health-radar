package com.ghr.tracker;

import com.ghr.tracker.web.dto.CountryDto;
import com.ghr.tracker.web.dto.DiseaseDto;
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
class CatalogControllerIT extends PostgresITBase {

    @LocalServerPort int port;
    @Autowired JdbcClient jdbc;

    private final RestClient rest = RestClient.create();

    private String base() { return "http://localhost:" + port + "/api/v1"; }

    @BeforeEach
    void seed() {
        jdbc.sql("delete from epi.metric").update();
        jdbc.sql("delete from epi.disease").update();
        jdbc.sql("delete from epi.country").update();
        jdbc.sql("insert into epi.disease(slug,name,category,description) values "
                + "('mpox','Mpox','viral','Monkeypox virus disease.'),"
                + "('cholera','Cholera','bacterial',null)").update();
        jdbc.sql("insert into epi.country(iso3,iso2,name,region,who_region,population) values "
                + "('USA','US','United States','Americas','AMR',331000000),"
                + "('NGA','NG','Nigeria','Africa','AFR',218500000)").update();
    }

    @Test
    void listsDiseases() {
        DiseaseDto[] body = rest.get().uri(base() + "/diseases")
                .retrieve().body(DiseaseDto[].class);
        assertThat(body).extracting(DiseaseDto::slug)
                .containsExactlyInAnyOrder("mpox", "cholera");
    }

    @Test
    void getsDiseaseBySlug() {
        DiseaseDto body = rest.get().uri(base() + "/diseases/mpox")
                .retrieve().body(DiseaseDto.class);
        assertThat(body).isEqualTo(new DiseaseDto("mpox", "Mpox", "viral", "Monkeypox virus disease."));
    }

    @Test
    void unknownDiseaseReturns404ProblemDetail() {
        ResponseProbe probe = rest.get().uri(base() + "/diseases/does-not-exist")
                .exchange((req, res) -> new ResponseProbe(
                        res.getStatusCode(),
                        res.getHeaders().getContentType() == null ? "" : res.getHeaders().getContentType().toString(),
                        new String(res.getBody().readAllBytes())));
        assertThat(probe.status().value()).isEqualTo(404);
        assertThat(probe.contentType()).contains("application/problem+json");
        assertThat(probe.body()).contains("Resource not found");
    }

    @Test
    void listsCountries() {
        CountryDto[] body = rest.get().uri(base() + "/countries")
                .retrieve().body(CountryDto[].class);
        assertThat(body).extracting(CountryDto::iso3)
                .containsExactlyInAnyOrder("USA", "NGA");
    }

    private record ResponseProbe(HttpStatusCode status, String contentType, String body) { }
}
