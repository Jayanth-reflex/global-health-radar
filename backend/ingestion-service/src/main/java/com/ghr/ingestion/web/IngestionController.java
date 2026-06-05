package com.ghr.ingestion.web;

import com.ghr.ingestion.source.flunet.FluNetIngestionJob;
import com.ghr.ingestion.source.owid.OwidIngestionJob;
import com.ghr.ingestion.source.whodon.WhoDonIngestionJob;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Internal, admin-only endpoint to trigger a source ingestion on demand. Not exposed through the
 * public gateway; used for ops/backfill and testing.
 */
@RestController
@RequestMapping("/internal/ingest")
public class IngestionController {

    private final OwidIngestionJob owidJob;
    private final WhoDonIngestionJob whoDonJob;
    private final FluNetIngestionJob fluNetJob;

    public IngestionController(OwidIngestionJob owidJob, WhoDonIngestionJob whoDonJob,
                              FluNetIngestionJob fluNetJob) {
        this.owidJob = owidJob;
        this.whoDonJob = whoDonJob;
        this.fluNetJob = fluNetJob;
    }

    @PostMapping("/owid")
    public JobRunDto owid(@RequestParam String disease,
                          @RequestParam String slug,
                          @RequestParam(defaultValue = "cases") String metric) {
        return JobRunDto.of(owidJob.run(disease, slug, metric));
    }

    @PostMapping("/who-don")
    public JobRunDto whoDon() {
        return JobRunDto.of(whoDonJob.run());
    }

    @PostMapping("/flunet")
    public JobRunDto fluNet() {
        return JobRunDto.of(fluNetJob.run());
    }
}
