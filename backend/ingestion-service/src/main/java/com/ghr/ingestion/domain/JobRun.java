package com.ghr.ingestion.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;

@Entity
@Table(schema = "ingestion", name = "job_run")
public class JobRun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "source_name", nullable = false)
    private String sourceName;

    @Column(name = "started_at", insertable = false, updatable = false)
    private OffsetDateTime startedAt;

    @Column(name = "finished_at")
    private OffsetDateTime finishedAt;

    @Column(nullable = false)
    private String status;

    @Column(name = "rows_upserted")
    private Integer rowsUpserted;

    private String error;

    protected JobRun() { }

    public JobRun(String sourceName, String status) {
        this.sourceName = sourceName;
        this.status = status;
    }

    public void finish(String status, Integer rowsUpserted, String error) {
        this.status = status;
        this.rowsUpserted = rowsUpserted;
        this.error = error;
        this.finishedAt = OffsetDateTime.now();
    }

    public Long getId() { return id; }
    public String getSourceName() { return sourceName; }
    public OffsetDateTime getStartedAt() { return startedAt; }
    public OffsetDateTime getFinishedAt() { return finishedAt; }
    public String getStatus() { return status; }
    public Integer getRowsUpserted() { return rowsUpserted; }
    public String getError() { return error; }
}
