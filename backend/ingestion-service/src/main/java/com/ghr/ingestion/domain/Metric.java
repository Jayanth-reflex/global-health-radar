package com.ghr.ingestion.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(schema = "epi", name = "metric")
public class Metric {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "disease_id", nullable = false)
    private Long diseaseId;

    @Column(name = "country_id")
    private Long countryId;

    @Column(name = "metric_date", nullable = false)
    private LocalDate metricDate;

    @Column(name = "metric_type", nullable = false)
    private String metricType;

    @Column(name = "value")
    private Double value;

    @Column(name = "per_capita")
    private Double perCapita;

    @Column(nullable = false)
    private String source;

    @Column(name = "ingested_at", insertable = false, updatable = false)
    private OffsetDateTime ingestedAt;

    protected Metric() { }

    public Long getId() { return id; }
    public Long getDiseaseId() { return diseaseId; }
    public Long getCountryId() { return countryId; }
    public LocalDate getMetricDate() { return metricDate; }
    public String getMetricType() { return metricType; }
    public Double getValue() { return value; }
    public Double getPerCapita() { return perCapita; }
    public String getSource() { return source; }
    public OffsetDateTime getIngestedAt() { return ingestedAt; }
}
