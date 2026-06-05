package com.ghr.watchlist;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;

import static org.assertj.core.api.Assertions.assertThat;

/** Verifies the Flyway app-schema migration creates the expected tables on a real Postgres. */
@SpringBootTest
class MigrationIT extends WatchlistITBase {

    @Autowired JdbcClient jdbc;

    @Test
    void appTablesExist() {
        for (String table : new String[]{"profile", "watchlist_item", "alert_pref", "notification"}) {
            Long count = jdbc.sql("select count(*) from app." + table).query(Long.class).single();
            assertThat(count).isZero();
        }
    }
}
