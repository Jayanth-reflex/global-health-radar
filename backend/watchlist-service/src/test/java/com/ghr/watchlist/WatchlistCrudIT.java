package com.ghr.watchlist;

import com.ghr.watchlist.web.dto.CreateWatchlistRequest;
import com.ghr.watchlist.web.dto.WatchlistItemDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.client.RestClient;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class WatchlistCrudIT extends WatchlistITBase {

    static final UUID USER_A = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    static final UUID USER_B = UUID.fromString("00000000-0000-0000-0000-00000000000b");

    @LocalServerPort int port;
    @Autowired JdbcClient jdbc;

    private final RestClient rest = RestClient.create();

    private String base() { return "http://localhost:" + port + "/api/v1/me/watchlist"; }

    @BeforeEach
    void clean() {
        jdbc.sql("delete from app.watchlist_item").update();
    }

    private WatchlistItemDto add(UUID user, String type, String ref) {
        return rest.post().uri(base())
                .header("Authorization", "Bearer " + tokenFor(user))
                .contentType(MediaType.APPLICATION_JSON)
                .body(new CreateWatchlistRequest(type, ref))
                .retrieve().body(WatchlistItemDto.class);
    }

    private WatchlistItemDto[] list(UUID user) {
        return rest.get().uri(base())
                .header("Authorization", "Bearer " + tokenFor(user))
                .retrieve().body(WatchlistItemDto[].class);
    }

    private int deleteStatus(UUID user, Long id) {
        return rest.delete().uri(base() + "/" + id)
                .header("Authorization", "Bearer " + tokenFor(user))
                .exchange((req, res) -> res.getStatusCode().value());
    }

    @Test
    void addListDelete() {
        WatchlistItemDto created = add(USER_A, "disease", "mpox");
        assertThat(created.id()).isNotNull();
        assertThat(list(USER_A)).extracting(WatchlistItemDto::targetRef).containsExactly("mpox");

        assertThat(deleteStatus(USER_A, created.id())).isEqualTo(204);
        assertThat(list(USER_A)).isEmpty();
    }

    @Test
    void addIsIdempotent() {
        add(USER_A, "country", "USA");
        add(USER_A, "country", "USA");
        assertThat(list(USER_A)).hasSize(1);
    }

    @Test
    void userBCannotSeeUserAItems() {
        add(USER_A, "disease", "cholera");
        assertThat(list(USER_B)).isEmpty();
    }

    @Test
    void userBCannotDeleteUserAItem() {
        WatchlistItemDto a = add(USER_A, "disease", "measles");
        assertThat(deleteStatus(USER_B, a.id())).isEqualTo(404);
        assertThat(list(USER_A)).hasSize(1); // still there
    }

    @Test
    void unauthenticatedIsRejected() {
        int status = rest.get().uri(base()).exchange((req, res) -> res.getStatusCode().value());
        assertThat(status).isEqualTo(401);
    }

    @Test
    void invalidTargetTypeIsRejected() {
        int status = rest.post().uri(base())
                .header("Authorization", "Bearer " + tokenFor(USER_A))
                .contentType(MediaType.APPLICATION_JSON)
                .body(new CreateWatchlistRequest("food", "pizza"))
                .exchange((req, res) -> res.getStatusCode().value());
        assertThat(status).isEqualTo(400);
    }
}
