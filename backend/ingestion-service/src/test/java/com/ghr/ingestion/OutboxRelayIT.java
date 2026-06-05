package com.ghr.ingestion;

import com.ghr.ingestion.domain.OutboxEvent;
import com.ghr.ingestion.outbox.OutboxRelay;
import com.ghr.ingestion.outbox.QueuePublisher;
import com.ghr.ingestion.repo.OutboxRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@SpringBootTest
@Testcontainers
class OutboxRelayIT {

    @Container
    static PostgreSQLContainer<?> db = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", db::getJdbcUrl);
        r.add("spring.datasource.username", db::getUsername);
        r.add("spring.datasource.password", db::getPassword);
    }

    @MockitoBean
    QueuePublisher publisher;

    @Autowired OutboxRelay relay;
    @Autowired OutboxRepository outbox;

    @BeforeEach
    void clean() {
        outbox.deleteAll();
    }

    @Test
    void relaysPendingEventsAndMarksProcessed() {
        outbox.save(new OutboxEvent("outbreak", "DON1", "outbreak.created", "{\"don\":\"DON1\"}"));
        outbox.save(new OutboxEvent("outbreak", "DON2", "outbreak.created", "{\"don\":\"DON2\"}"));

        int relayed = relay.relay();

        assertThat(relayed).isEqualTo(2);
        verify(publisher, times(2)).publish(eq("outbreak_events"), anyString());
        assertThat(outbox.findByProcessedAtIsNullOrderByCreatedAtAsc()).isEmpty();
    }

    @Test
    void secondRelayHasNothingToDo() {
        outbox.save(new OutboxEvent("outbreak", "DON1", "outbreak.created", "{\"don\":\"DON1\"}"));
        relay.relay();

        int relayedAgain = relay.relay();

        assertThat(relayedAgain).isEqualTo(0);
    }
}
