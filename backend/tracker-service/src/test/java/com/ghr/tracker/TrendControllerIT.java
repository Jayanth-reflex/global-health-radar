package com.ghr.tracker;

import com.ghr.tracker.web.dto.TrendPointDto;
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
class TrendControllerIT extends PostgresITBase {

    @LocalServerPort int port;
    @Autowired JdbcClient jdbc;

    private final RestClient rest = RestClient.create();

    private String base() { return "http://localhost:" + port + "/api/v1"; }

    @BeforeEach
    void seed() {
        jdbc.sql("delete from epi.metric").update();
        jdbc.sql("delete from epi.disease").update();
        jdbc.sql("delete from epi.country").update();
        jdbc.sql("insert into epi.disease(slug,name,category) values ('mpox','Mpox','viral')").update();
        jdbc.sql("insert into epi.country(iso3,iso2,name) values ('USA','US','United States')").update();
        metric("USA", "2024-08-01", 10.0);
        metric("USA", "2024-08-03", 20.0);
        metric("USA", "2024-08-05", 30.0);
        metric(null, "2024-08-01", 100.0);
        metric(null, "2024-08-05", 300.0);
    }

    private void metric(String iso3, String date, Double val) {
        String sql = (iso3 == null)
                ? "insert into epi.metric(disease_id,country_id,metric_date,metric_type,value,source) "
                  + "select d.id, null, :d::date, 'cases', :v, 'test' from epi.disease d where d.slug='mpox'"
                : "insert into epi.metric(disease_id,country_id,metric_date,metric_type,value,source) "
                  + "select d.id, c.id, :d::date, 'cases', :v, 'test' from epi.disease d, epi.country c "
                  + "where d.slug='mpox' and c.iso3=:iso3";
        var spec = jdbc.sql(sql).param("d", date).param("v", val);
        if (iso3 != null) spec = spec.param("iso3", iso3);
        spec.update();
    }

    @Test
    void countrySeriesOrderedAndDateFiltered() {
        TrendPointDto[] pts = rest.get()
                .uri(base() + "/trends?disease=mpox&metric=cases&country=USA&from=2024-08-01&to=2024-08-04")
                .retrieve().body(TrendPointDto[].class);
        assertThat(pts).extracting(TrendPointDto::value).containsExactly(10.0, 20.0);
    }

    @Test
    void globalSeriesWhenNoCountry() {
        TrendPointDto[] pts = rest.get()
                .uri(base() + "/trends?disease=mpox&metric=cases&from=2024-08-01&to=2024-08-31")
                .retrieve().body(TrendPointDto[].class);
        assertThat(pts).extracting(TrendPointDto::value).containsExactly(100.0, 300.0);
    }

    @Test
    void fromAfterToReturns400() {
        ResponseProbe p = probe(base() + "/trends?disease=mpox&metric=cases&from=2024-08-31&to=2024-08-01");
        assertThat(p.status().value()).isEqualTo(400);
        assertThat(p.contentType()).contains("application/problem+json");
        assertThat(p.body()).contains("Bad request");
    }

    @Test
    void missingRequiredParameterReturns400() {
        ResponseProbe p = probe(base() + "/trends?disease=mpox&from=2024-08-01&to=2024-08-31");
        assertThat(p.status().value()).isEqualTo(400);
        assertThat(p.body()).contains("Invalid request parameter");
    }

    @Test
    void malformedDateReturns400() {
        ResponseProbe p = probe(base() + "/trends?disease=mpox&metric=cases&from=not-a-date&to=2024-08-31");
        assertThat(p.status().value()).isEqualTo(400);
        assertThat(p.body()).contains("Invalid request parameter");
    }

    private ResponseProbe probe(String url) {
        return rest.get().uri(url).exchange((req, res) -> new ResponseProbe(
                res.getStatusCode(),
                res.getHeaders().getContentType() == null ? "" : res.getHeaders().getContentType().toString(),
                new String(res.getBody().readAllBytes())));
    }

    private record ResponseProbe(HttpStatusCode status, String contentType, String body) { }
}
