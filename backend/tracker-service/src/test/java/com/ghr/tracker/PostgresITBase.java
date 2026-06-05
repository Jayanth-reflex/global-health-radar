package com.ghr.tracker;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Shared base for tracker integration tests: a real arm64-native Postgres via Testcontainers,
 * with the read schema applied by test-scoped Flyway ({@code db/migration/V1__read_schema.sql}).
 *
 * <p>Uses the <b>singleton-container</b> pattern (started once in a static initializer, never
 * stopped per class) rather than {@code @Testcontainers}/{@code @Container}: the Spring
 * TestContext cache reuses one application context across these ITs, so the container's port must
 * stay stable for the whole JVM. Per-class lifecycle would stop the container after the first IT
 * and leave the cached HikariCP pointing at a dead port. Ryuk reaps the container at JVM exit.
 */
public abstract class PostgresITBase {

    static final PostgreSQLContainer<?> db = new PostgreSQLContainer<>("postgres:16-alpine");

    static {
        db.start();
    }

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", db::getJdbcUrl);
        r.add("spring.datasource.username", db::getUsername);
        r.add("spring.datasource.password", db::getPassword);
        r.add("spring.flyway.enabled", () -> true);
    }
}
