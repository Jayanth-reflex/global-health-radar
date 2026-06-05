package com.ghr.ingestion.schedule;

import com.ghr.ingestion.source.flunet.FluNetIngestionJob;
import com.ghr.ingestion.source.owid.OwidIngestionJob;
import com.ghr.ingestion.source.whodon.WhoDonIngestionJob;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Schedules the source ingestion jobs. Disabled by default; enable per environment with
 * {@code ghr.ingestion.scheduling.enabled=true} (so tests and ad-hoc runs don't auto-poll).
 * Cron expressions are overridable per source.
 */
@Component
@ConditionalOnProperty(value = "ghr.ingestion.scheduling.enabled", havingValue = "true")
public class IngestionScheduler {

    private final OwidIngestionJob owid;
    private final WhoDonIngestionJob whoDon;
    private final FluNetIngestionJob fluNet;

    public IngestionScheduler(OwidIngestionJob owid, WhoDonIngestionJob whoDon, FluNetIngestionJob fluNet) {
        this.owid = owid;
        this.whoDon = whoDon;
        this.fluNet = fluNet;
    }

    @Scheduled(cron = "${ghr.ingestion.owid.cron:0 0 3 * * *}")        // daily 03:00
    void runOwid() {
        owid.run("mpox", "monkeypox-confirmed-cases", "cases");
    }

    @Scheduled(cron = "${ghr.ingestion.whodon.cron:0 0 * * * *}")      // hourly
    void runWhoDon() {
        whoDon.run();
    }

    @Scheduled(cron = "${ghr.ingestion.flunet.cron:0 0 4 * * MON}")    // weekly Mon 04:00
    void runFluNet() {
        fluNet.run();
    }
}
