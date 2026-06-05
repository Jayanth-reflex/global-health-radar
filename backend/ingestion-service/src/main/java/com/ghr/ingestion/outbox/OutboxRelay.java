package com.ghr.ingestion.outbox;

import com.ghr.ingestion.domain.OutboxEvent;
import com.ghr.ingestion.repo.OutboxRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * Drains unprocessed outbox rows to the durable queue and marks them processed.
 * At-least-once: if marking fails after a publish, the event re-publishes next run (consumers
 * must be idempotent).
 */
@Component
public class OutboxRelay {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);
    private static final String QUEUE = "outbreak_events";

    private final OutboxRepository outbox;
    private final QueuePublisher publisher;

    public OutboxRelay(OutboxRepository outbox, QueuePublisher publisher) {
        this.outbox = outbox;
        this.publisher = publisher;
    }

    @Transactional
    public int relay() {
        List<OutboxEvent> pending = outbox.findByProcessedAtIsNullOrderByCreatedAtAsc();
        OffsetDateTime now = OffsetDateTime.now();
        for (OutboxEvent event : pending) {
            publisher.publish(QUEUE, event.getPayload());
            event.markProcessed(now);
        }
        outbox.saveAll(pending);
        if (!pending.isEmpty()) {
            log.info("relayed {} outbox events to {}", pending.size(), QUEUE);
        }
        return pending.size();
    }
}
