package com.ghr.watchlist;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Base for watchlist-service integration tests: a singleton arm64-native Postgres (started once in a
 * static block; the Spring TestContext cache reuses one context across IT classes, so the port must
 * stay stable). Flyway applies the app schema; the RLS migration no-ops on plain postgres.
 */
public abstract class WatchlistITBase {

    static final PostgreSQLContainer<?> DB = new PostgreSQLContainer<>("postgres:16-alpine");

    static {
        DB.start();
    }

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", DB::getJdbcUrl);
        registry.add("spring.datasource.username", DB::getUsername);
        registry.add("spring.datasource.password", DB::getPassword);
    }
}
