package com.ghr.ingestion.outbox;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;

/** Publishes to a Supabase pgmq queue via {@code pgmq.send}. */
@Component
public class PgmqPublisher implements QueuePublisher {

    private final JdbcTemplate jdbc;

    public PgmqPublisher(DataSource dataSource) {
        this.jdbc = new JdbcTemplate(dataSource);
    }

    @Override
    public void publish(String queue, String jsonPayload) {
        jdbc.queryForObject("select pgmq.send(?, cast(? as jsonb))", Long.class, queue, jsonPayload);
    }
}
