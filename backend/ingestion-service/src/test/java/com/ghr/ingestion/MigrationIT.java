package com.ghr.ingestion;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import javax.sql.DataSource;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Testcontainers
class MigrationIT {

    @Container
    static PostgreSQLContainer<?> db = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", db::getJdbcUrl);
        r.add("spring.datasource.username", db::getUsername);
        r.add("spring.datasource.password", db::getPassword);
    }

    @Autowired
    DataSource dataSource;

    @Test
    void migrationsCreateCoreTables() throws Exception {
        try (var c = dataSource.getConnection();
             var rs = c.createStatement().executeQuery(
                     "select count(*) from information_schema.tables " +
                     "where table_schema in ('epi','outbreaks','ingestion')")) {
            rs.next();
            assertThat(rs.getInt(1)).isGreaterThanOrEqualTo(6);
        }
    }
}
