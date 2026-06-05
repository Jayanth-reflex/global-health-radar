package com.ghr.ingestion.web;

import com.ghr.ingestion.domain.JobRun;

/** API view of a job run (never exposes the entity directly). */
public record JobRunDto(String source, String status, Integer rowsUpserted, String error) {

    public static JobRunDto of(JobRun job) {
        return new JobRunDto(job.getSourceName(), job.getStatus(), job.getRowsUpserted(), job.getError());
    }
}
