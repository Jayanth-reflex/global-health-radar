package com.ghr.ingestion.source.whodon;

import com.ghr.ingestion.domain.OutboxEvent;
import com.ghr.ingestion.domain.OutbreakAlert;
import com.ghr.ingestion.repo.OutboxRepository;
import com.ghr.ingestion.repo.OutbreakAlertRepository;
import com.ghr.ingestion.source.whodon.WhoDonMapper.AlertDto;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

/**
 * Upserts a WHO DON alert and — for a genuinely new alert — writes an outbox event in the SAME
 * transaction (transactional outbox). A separate component so the @Transactional proxy applies
 * (self-invocation from the job would bypass it).
 */
@Component
public class OutbreakUpserter {

    private final OutbreakAlertRepository alerts;
    private final OutboxRepository outbox;
    private final ObjectMapper objectMapper;

    public OutbreakUpserter(OutbreakAlertRepository alerts, OutboxRepository outbox, ObjectMapper objectMapper) {
        this.alerts = alerts;
        this.outbox = outbox;
        this.objectMapper = objectMapper;
    }

    /** @return true if a new alert (and its outbox event) was created. */
    @Transactional
    public boolean upsert(AlertDto dto) {
        if (alerts.findByDonId(dto.donId()).isPresent()) {
            return false;
        }
        alerts.save(new OutbreakAlert(dto.donId(), dto.title(), dto.summary(),
                null, null, dto.url(), dto.publishedAt()));
        outbox.save(new OutboxEvent("outbreak", dto.donId(), "outbreak.created",
                objectMapper.writeValueAsString(dto)));
        return true;
    }
}
