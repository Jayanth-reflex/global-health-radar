package com.ghr.watchlist;

import com.ghr.watchlist.web.dto.AlertPrefDto;
import com.ghr.watchlist.web.dto.UpdateAlertPrefRequest;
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
class AlertPrefIT extends WatchlistITBase {

    static final UUID USER_A = UUID.fromString("00000000-0000-0000-0000-0000000000a1");
    static final UUID USER_B = UUID.fromString("00000000-0000-0000-0000-0000000000b1");

    @LocalServerPort int port;
    @Autowired JdbcClient jdbc;

    private final RestClient rest = RestClient.create();

    private String url() { return "http://localhost:" + port + "/api/v1/me/alert-prefs"; }

    @BeforeEach
    void clean() {
        jdbc.sql("delete from app.alert_pref").update();
    }

    private AlertPrefDto get(UUID user) {
        return rest.get().uri(url())
                .header("Authorization", "Bearer " + tokenFor(user))
                .retrieve().body(AlertPrefDto.class);
    }

    private AlertPrefDto put(UUID user, boolean enabled) {
        return rest.put().uri(url())
                .header("Authorization", "Bearer " + tokenFor(user))
                .contentType(MediaType.APPLICATION_JSON)
                .body(new UpdateAlertPrefRequest(enabled))
                .retrieve().body(AlertPrefDto.class);
    }

    @Test
    void defaultIsInAppEnabled() {
        assertThat(get(USER_A)).isEqualTo(new AlertPrefDto("in_app", true));
    }

    @Test
    void updatePersistsAndIsScoped() {
        assertThat(put(USER_A, false).enabled()).isFalse();
        assertThat(get(USER_A).enabled()).isFalse();
        // user B unaffected -> still default
        assertThat(get(USER_B).enabled()).isTrue();
    }
}
