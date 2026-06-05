package com.ghr.ingestion.source.whodon;

import com.ghr.ingestion.domain.JobRun;
import com.ghr.ingestion.repo.JobRunRepository;
import com.ghr.ingestion.source.whodon.WhoDonMapper.AlertDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;

/** Pulls WHO Disease Outbreak News, upserts alerts, and emits outbox events for new ones. */
@Component
public class WhoDonIngestionJob {

    private static final Logger log = LoggerFactory.getLogger(WhoDonIngestionJob.class);

    private final WhoDonClient client;
    private final WhoDonMapper mapper;
    private final OutbreakUpserter upserter;
    private final JobRunRepository jobRuns;

    public WhoDonIngestionJob(WhoDonClient client, WhoDonMapper mapper,
                              OutbreakUpserter upserter, JobRunRepository jobRuns) {
        this.client = client;
        this.mapper = mapper;
        this.upserter = upserter;
        this.jobRuns = jobRuns;
    }

    public JobRun run() {
        JobRun job = jobRuns.save(new JobRun("who-don", "RUNNING"));
        try {
            List<AlertDto> dtos = mapper.parse(client.fetchDiseaseOutbreakNews());
            int created = 0;
            for (AlertDto dto : dtos) {
                if (upserter.upsert(dto)) {
                    created++;
                }
            }
            job.finish("SUCCESS", created, null);
            log.info("WHO DON ingest -> {} new alerts", created);
        } catch (Exception e) {
            job.finish("FAILED", 0, e.getMessage());
            log.warn("WHO DON ingest failed: {}", e.getMessage());
        }
        return jobRuns.save(job);
    }
}
