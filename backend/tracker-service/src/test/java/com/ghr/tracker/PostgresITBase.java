package com.ghr.tracker;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;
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

    @Autowired(required = false)
    private CacheManager cacheManager;

    /**
     * Clears all caches before each test. Runs before subclass {@code @BeforeEach} seed methods
     * (JUnit invokes superclass callbacks first), so endpoint ITs that reseed per test never read a
     * stale cached result carried over from an earlier test in the reused application context.
     */
    @BeforeEach
    void clearCaches() {
        if (cacheManager != null) {
            cacheManager.getCacheNames().forEach(name -> {
                var cache = cacheManager.getCache(name);
                if (cache != null) cache.clear();
            });
        }
    }
}
