package com.ghr.tracker;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Shared base for tracker integration tests: a real arm64-native Postgres via Testcontainers,
 * with the read schema applied by test-scoped Flyway ({@code db/migration/V1__read_schema.sql}).
 * Subclasses add their own {@code @SpringBootTest} web environment.
 */
@Testcontainers
public abstract class PostgresITBase {

    @Container
    static PostgreSQLContainer<?> db = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", db::getJdbcUrl);
        r.add("spring.datasource.username", db::getUsername);
        r.add("spring.datasource.password", db::getPassword);
        r.add("spring.flyway.enabled", () -> true);
    }
}
