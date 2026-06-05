package com.ghr.watchlist;

import com.ghr.watchlist.web.dto.NotificationDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.client.RestClient;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class NotificationIT extends WatchlistITBase {

    static final UUID USER_A = UUID.fromString("00000000-0000-0000-0000-0000000000a2");
    static final UUID USER_B = UUID.fromString("00000000-0000-0000-0000-0000000000b2");

    @LocalServerPort int port;
    @Autowired JdbcClient jdbc;

    private final RestClient rest = RestClient.create();

    private String base() { return "http://localhost:" + port + "/api/v1/me/notifications"; }

    @BeforeEach
    void seed() {
        jdbc.sql("delete from app.notification").update();
        insert(USER_A, 1L, "Mpox");
        insert(USER_A, 2L, "Cholera");
        insert(USER_B, 1L, "Mpox");
    }

    private void insert(UUID user, Long alertId, String title) {
        jdbc.sql("insert into app.notification(user_id,type,title,body,outbreak_alert_id,read) "
                        + "values (:u,'outbreak.matched',:t,:b,:a,false)")
                .param("u", user).param("t", title).param("b", "New: " + title).param("a", alertId)
                .update();
    }

    private NotificationDto[] list(UUID user) {
        return rest.get().uri(base())
                .header("Authorization", "Bearer " + tokenFor(user))
                .retrieve().body(NotificationDto[].class);
    }

    private int markReadStatus(UUID user, Long id) {
        return rest.post().uri(base() + "/" + id + "/read")
                .header("Authorization", "Bearer " + tokenFor(user))
                .exchange((req, res) -> res.getStatusCode().value());
    }

    private Long firstNotificationId(UUID user) {
        return jdbc.sql("select id from app.notification where user_id = :u order by id limit 1")
                .param("u", user).query(Long.class).single();
    }

    @Test
    void listReturnsOnlyOwnNotifications() {
        assertThat(list(USER_A)).hasSize(2);
        assertThat(list(USER_B)).hasSize(1);
    }

    @Test
    void markReadFlipsTheFlag() {
        Long id = firstNotificationId(USER_A);
        assertThat(markReadStatus(USER_A, id)).isEqualTo(204);

        boolean read = jdbc.sql("select read from app.notification where id = :id")
                .param("id", id).query(Boolean.class).single();
        assertThat(read).isTrue();
    }

    @Test
    void userBCannotMarkUserANotificationRead() {
        Long aId = firstNotificationId(USER_A);
        assertThat(markReadStatus(USER_B, aId)).isEqualTo(404);

        boolean read = jdbc.sql("select read from app.notification where id = :id")
                .param("id", aId).query(Boolean.class).single();
        assertThat(read).isFalse(); // untouched
    }
}
