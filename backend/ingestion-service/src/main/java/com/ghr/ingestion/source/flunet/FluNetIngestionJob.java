package com.ghr.ingestion.source.flunet;

import com.ghr.ingestion.domain.Country;
import com.ghr.ingestion.domain.Disease;
import com.ghr.ingestion.domain.JobRun;
import com.ghr.ingestion.repo.CountryRepository;
import com.ghr.ingestion.repo.DiseaseRepository;
import com.ghr.ingestion.repo.JobRunRepository;
import com.ghr.ingestion.repo.MetricRepository;
import com.ghr.ingestion.source.flunet.FluNetCsvParser.FluNetRow;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.stereotype.Component;

import java.util.List;

/** Pulls WHO FluNet weekly counts and upserts influenza "positive" metrics per country. */
@Component
public class FluNetIngestionJob {

    private static final Logger log = LoggerFactory.getLogger(FluNetIngestionJob.class);
    private static final String SOURCE = "who_flunet";
    private static final String DISEASE = "influenza";
    private static final String METRIC_TYPE = "positive";

    private final FluNetClient client;
    private final FluNetCsvParser parser;
    private final DiseaseRepository diseases;
    private final CountryRepository countries;
    private final MetricRepository metrics;
    private final JobRunRepository jobRuns;
    private final CircuitBreakerFactory<?, ?> circuitBreakers;

    public FluNetIngestionJob(FluNetClient client, FluNetCsvParser parser, DiseaseRepository diseases,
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

    public JobRun run() {
        JobRun job = jobRuns.save(new JobRun(SOURCE, "RUNNING"));
        try {
            Disease disease = diseases.findBySlug(DISEASE)
                    .orElseThrow(() -> new IllegalArgumentException("unknown disease: " + DISEASE));
            String csv = circuitBreakers.create("flunet").run(client::fetchFluNet);
            List<FluNetRow> rows = parser.parse(csv);
            int upserted = 0;
            for (FluNetRow row : rows) {
                String code = row.iso3();
                if (code == null || code.length() != 3 || row.value() == null) {
                    continue;
                }
                Long countryId = countries.findByIso3(code)
                        .orElseGet(() -> countries.save(new Country(code, null, code)))
                        .getId();
                metrics.upsert(disease.getId(), countryId, row.weekStart(), METRIC_TYPE, row.value(), null, SOURCE);
                upserted++;
            }
            job.finish("SUCCESS", upserted, null);
            log.info("FluNet ingest -> {} rows upserted", upserted);
        } catch (Exception e) {
            job.finish("FAILED", 0, e.getMessage());
            log.warn("FluNet ingest failed: {}", e.getMessage());
        }
        return jobRuns.save(job);
    }
}
