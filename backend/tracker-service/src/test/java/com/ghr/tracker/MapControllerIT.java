package com.ghr.tracker;

import com.ghr.tracker.web.dto.MapCellDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class MapControllerIT extends PostgresITBase {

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
        jdbc.sql("insert into epi.country(iso3,iso2,name) values ('USA','US','United States'),('NGA','NG','Nigeria')").update();
        // USA cases: latest (2024-08-05) value should win over the earlier 2024-08-01
        metric("mpox", "USA", "2024-08-01", "cases", 10.0, 0.03);
        metric("mpox", "USA", "2024-08-05", "cases", 30.0, 0.09);
        metric("mpox", "NGA", "2024-08-02", "cases", 3.0, 0.01);
        // global row (country_id null) must be excluded from the per-country map
        metric("mpox", null, "2024-08-05", "cases", 500.0, null);
        // a different metric must be filtered out
        metric("mpox", "USA", "2024-08-05", "deaths", 1.0, null);
    }

    private void metric(String slug, String iso3, String date, String type, Double val, Double pc) {
        String sql = (iso3 == null)
                ? "insert into epi.metric(disease_id,country_id,metric_date,metric_type,value,per_capita,source) "
                  + "select d.id, null, :d::date, :t, :v, :p, 'test' from epi.disease d where d.slug=:slug"
                : "insert into epi.metric(disease_id,country_id,metric_date,metric_type,value,per_capita,source) "
                  + "select d.id, c.id, :d::date, :t, :v, :p, 'test' from epi.disease d, epi.country c "
                  + "where d.slug=:slug and c.iso3=:iso3";
        var spec = jdbc.sql(sql).param("d", date).param("t", type).param("v", val).param("p", pc).param("slug", slug);
        if (iso3 != null) spec = spec.param("iso3", iso3);
        spec.update();
    }

    @Test
    void mapReturnsLatestPerCountryExcludingGlobalAndOtherMetrics() {
        MapCellDto[] cells = rest.get().uri(base() + "/map?disease=mpox&metric=cases")
                .retrieve().body(MapCellDto[].class);

        assertThat(cells).containsExactlyInAnyOrder(
                new MapCellDto("USA", "United States", 30.0, 0.09),
                new MapCellDto("NGA", "Nigeria", 3.0, 0.01));
    }

    @Test
    void mapIsEmptyForUnknownDisease() {
        MapCellDto[] cells = rest.get().uri(base() + "/map?disease=ebola&metric=cases")
                .retrieve().body(MapCellDto[].class);
        assertThat(cells).isEmpty();
    }
}
