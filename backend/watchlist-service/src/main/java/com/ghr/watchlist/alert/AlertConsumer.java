package com.ghr.watchlist.alert;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Drains the pgmq {@code outbreak_events} queue and runs the matcher for each message, then deletes
 * it (at-least-once; the matcher is idempotent). Active only where pgmq exists (Supabase), gated by
 * {@code ghr.alerts.consumer.enabled} — mirrors ingestion's pgmq publisher, which is likewise not
 * exercised on the plain-postgres test container.
 */
@Component
@EnableScheduling
@ConditionalOnProperty(value = "ghr.alerts.consumer.enabled", havingValue = "true")
public class AlertConsumer {

    private static final Logger log = LoggerFactory.getLogger(AlertConsumer.class);
    private static final String QUEUE = "outbreak_events";

    private final JdbcClient jdbc;
    private final OutbreakMatcher matcher;

    public AlertConsumer(JdbcClient jdbc, OutbreakMatcher matcher) {
        this.jdbc = jdbc;
        this.matcher = matcher;
    }

    @Scheduled(fixedDelayString = "${ghr.alerts.consumer.poll-ms:15000}")
    public void poll() {
        var messages = jdbc.sql("select msg_id, (message->>'donId') as don_id "
                        + "from pgmq.read(:q, 30, 10)")
                .param("q", QUEUE)
                .query((rs, n) -> new Message(rs.getLong("msg_id"), rs.getString("don_id")))
                .list();
        for (Message message : messages) {
            try {
                if (message.donId() != null) {
                    matcher.match(message.donId());
                }
                jdbc.sql("select pgmq.delete(:q, :id)").param("q", QUEUE).param("id", message.msgId())
                        .query(Boolean.class).optional();
            } catch (RuntimeException ex) {
                log.warn("Failed to process outbreak event msg_id={}, leaving for retry", message.msgId(), ex);
            }
        }
    }

    private record Message(long msgId, String donId) { }
}
