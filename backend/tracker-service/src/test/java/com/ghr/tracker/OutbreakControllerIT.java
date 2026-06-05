package com.ghr.tracker;

import com.ghr.tracker.web.dto.OutbreakDto;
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
class OutbreakControllerIT extends PostgresITBase {

    @LocalServerPort int port;
    @Autowired JdbcClient jdbc;

    private final RestClient rest = RestClient.create();

    private String base() { return "http://localhost:" + port + "/api/v1"; }

    @BeforeEach
    void seed() {
        jdbc.sql("delete from outbreaks.outbreak_alert").update();
        alert("DON470", "Mpox - African Region", "mpox", "AFR", "2024-08-14T00:00:00Z");
        alert("DON471", "Cholera - EMR", "cholera", "EMR", "2024-08-20T00:00:00Z");
        alert("DON472", "Mpox - Americas", "mpox", "AMR", "2024-08-25T00:00:00Z");
    }

    private void alert(String donId, String title, String slug, String region, String published) {
        jdbc.sql("insert into outbreaks.outbreak_alert(don_id,title,disease_slug,who_region,published_at) "
                        + "values (:id,:t,:s,:r,:p::timestamptz)")
                .param("id", donId).param("t", title).param("s", slug).param("r", region).param("p", published)
                .update();
    }

    @Test
    void pagedNewestFirst() {
        OutbreakPage pg = rest.get().uri(base() + "/outbreaks?page=0&size=2")
                .retrieve().body(OutbreakPage.class);
        assertThat(pg.totalElements()).isEqualTo(3);
        assertThat(pg.totalPages()).isEqualTo(2);
        assertThat(pg.content()).extracting(OutbreakDto::donId).containsExactly("DON472", "DON471");
    }

    @Test
    void filtersByDisease() {
        OutbreakPage pg = rest.get().uri(base() + "/outbreaks?disease=mpox")
                .retrieve().body(OutbreakPage.class);
        assertThat(pg.content()).extracting(OutbreakDto::donId).containsExactly("DON472", "DON470");
    }

    @Test
    void filtersByRegion() {
        OutbreakPage pg = rest.get().uri(base() + "/outbreaks?region=AFR")
                .retrieve().body(OutbreakPage.class);
        assertThat(pg.content()).extracting(OutbreakDto::donId).containsExactly("DON470");
    }

    @Test
    void filtersBySince() {
        OutbreakPage pg = rest.get().uri(base() + "/outbreaks?since=2024-08-21T00:00:00Z")
                .retrieve().body(OutbreakPage.class);
        assertThat(pg.content()).extracting(OutbreakDto::donId).containsExactly("DON472");
    }

    @Test
    void detailById() {
        OutbreakPage pg = rest.get().uri(base() + "/outbreaks?region=AFR")
                .retrieve().body(OutbreakPage.class);
        Long id = pg.content()[0].id();

        OutbreakDto dto = rest.get().uri(base() + "/outbreaks/" + id)
                .retrieve().body(OutbreakDto.class);
        assertThat(dto.donId()).isEqualTo("DON470");
    }

    @Test
    void unknownDetailReturns404() {
        ResponseProbe p = rest.get().uri(base() + "/outbreaks/999999")
                .exchange((req, res) -> new ResponseProbe(
                        res.getStatusCode(),
                        new String(res.getBody().readAllBytes())));
        assertThat(p.status().value()).isEqualTo(404);
        assertThat(p.body()).contains("Resource not found");
    }

    private record OutbreakPage(OutbreakDto[] content, int page, int size,
                                long totalElements, int totalPages) { }

    private record ResponseProbe(HttpStatusCode status, String body) { }
}
