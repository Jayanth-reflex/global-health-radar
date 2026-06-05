package com.ghr.ingestion.source.owid;

import com.ghr.ingestion.domain.Country;
import com.ghr.ingestion.domain.Disease;
import com.ghr.ingestion.domain.JobRun;
import com.ghr.ingestion.repo.CountryRepository;
import com.ghr.ingestion.repo.DiseaseRepository;
import com.ghr.ingestion.repo.JobRunRepository;
import com.ghr.ingestion.repo.MetricRepository;
import com.ghr.ingestion.source.owid.OwidCsvParser.OwidRow;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Pulls an OWID grapher dataset, normalizes rows to {@code epi.metric}, and records a job run.
 * The external fetch is wrapped in a circuit breaker. Country rows are resolved by ISO-3 (created
 * on first sight); {@code OWID_WRL} maps to a global metric (null country); other {@code OWID_*}
 * aggregates are skipped. Upserts are idempotent, so re-running never duplicates.
 */
@Component
public class OwidIngestionJob {

    private static final Logger log = LoggerFactory.getLogger(OwidIngestionJob.class);
    private static final String SOURCE = "owid";
    private static final String WORLD = "OWID_WRL";

    private final OwidClient client;
    private final OwidCsvParser parser;
    private final DiseaseRepository diseases;
    private final CountryRepository countries;
    private final MetricRepository metrics;
    private final JobRunRepository jobRuns;
    private final CircuitBreakerFactory<?, ?> circuitBreakers;

    public OwidIngestionJob(OwidClient client, OwidCsvParser parser, DiseaseRepository diseases,
                            CountryRepository countries, MetricRepository metrics, JobRunRepository jobRuns,
                            CircuitBreakerFactory<?, ?> circuitBreakers) {
        this.client = client;
        this.parser = parser;
        this.diseases = diseases;
        this.countries = countries;
        this.metrics = metrics;
        this.jobRuns = jobRuns;
        this.circuitBreakers = circuitBreakers;
    }

    public JobRun run(String diseaseSlug, String owidSlug, String metricType) {
        JobRun job = jobRuns.save(new JobRun(SOURCE + ":" + owidSlug, "RUNNING"));
        try {
            Disease disease = diseases.findBySlug(diseaseSlug)
                    .orElseThrow(() -> new IllegalArgumentException("unknown disease: " + diseaseSlug));
            String csv = circuitBreakers.create("owid").run(() -> client.fetchCsv(owidSlug));
            List<OwidRow> rows = parser.parse(csv);
            int upserted = 0;
            for (OwidRow row : rows) {
                String code = row.code();
                Long countryId;
                if (WORLD.equals(code)) {
                    countryId = null;
                } else if (code == null || code.length() != 3 || code.startsWith("OWID_")) {
                    continue;
                } else {
                    countryId = countries.findByIso3(code)
                            .orElseGet(() -> countries.save(
                                    new Country(code, null, row.entity() != null ? row.entity() : code)))
                            .getId();
                }
                metrics.upsert(disease.getId(), countryId, row.day(), metricType, row.value(), null, SOURCE);
                upserted++;
            }
            job.finish("SUCCESS", upserted, null);
            log.info("OWID ingest {} -> {} rows upserted", owidSlug, upserted);
        } catch (Exception e) {
            job.finish("FAILED", 0, e.getMessage());
            log.warn("OWID ingest {} failed: {}", owidSlug, e.getMessage());
        }
        return jobRuns.save(job);
    }
}
