package com.ghr.watchlist;

import com.ghr.watchlist.alert.OutbreakMatcher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class OutbreakMatcherIT extends WatchlistITBase {

    static final UUID USER_DISEASE = UUID.fromString("00000000-0000-0000-0000-0000000000d1");
    static final UUID USER_COUNTRY = UUID.fromString("00000000-0000-0000-0000-0000000000c1");
    static final UUID USER_OTHER = UUID.fromString("00000000-0000-0000-0000-0000000000f1");

    @Autowired OutbreakMatcher matcher;
    @Autowired JdbcClient jdbc;

    @BeforeEach
    void seed() {
        jdbc.sql("delete from app.notification").update();
        jdbc.sql("delete from app.watchlist_item").update();
        jdbc.sql("delete from outbreaks.outbreak_alert").update();
        jdbc.sql("insert into outbreaks.outbreak_alert(don_id,title,disease_slug,country_codes) "
                        + "values ('DON900','Mpox multi-country','mpox', cast('{USA,NGA}' as text[]))")
                .update();
        watch(USER_DISEASE, "disease", "mpox");
        watch(USER_COUNTRY, "country", "USA");
        watch(USER_OTHER, "country", "FRA"); // not affected
    }

    private void watch(UUID user, String type, String ref) {
        jdbc.sql("insert into app.watchlist_item(user_id,target_type,target_ref) values (:u,:t,:r)")
                .param("u", user).param("t", type).param("r", ref).update();
    }

    private long notifications(UUID user) {
        return jdbc.sql("select count(*) from app.notification where user_id = :u")
                .param("u", user).query(Long.class).single();
    }

    @Test
    void matchesDiseaseAndCountryWatchersOnly() {
        int created = matcher.match("DON900");

        assertThat(created).isEqualTo(2);
        assertThat(notifications(USER_DISEASE)).isEqualTo(1);
        assertThat(notifications(USER_COUNTRY)).isEqualTo(1);
        assertThat(notifications(USER_OTHER)).isZero();
    }

    @Test
    void reprocessingIsIdempotent() {
        matcher.match("DON900");
        int secondRun = matcher.match("DON900");

        assertThat(secondRun).isZero();
        assertThat(notifications(USER_DISEASE)).isEqualTo(1);
        assertThat(notifications(USER_COUNTRY)).isEqualTo(1);
    }

    @Test
    void unknownDonIdMatchesNothing() {
        assertThat(matcher.match("DON-does-not-exist")).isZero();
    }
}
