package com.ghr.tracker.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;

/** Read-only view of {@code outbreaks.outbreak_alert} (owned/written by ingestion-service). */
@Entity
@Table(schema = "outbreaks", name = "outbreak_alert")
public class OutbreakAlert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "don_id", nullable = false, unique = true)
    private String donId;

    @Column(nullable = false)
    private String title;

    private String summary;

    @Column(name = "disease_slug")
    private String diseaseSlug;

    @Column(name = "who_region")
    private String whoRegion;

    private String url;

    @Column(name = "published_at")
    private OffsetDateTime publishedAt;

    @Column(name = "ingested_at", insertable = false, updatable = false)
    private OffsetDateTime ingestedAt;

    protected OutbreakAlert() { }

    public OutbreakAlert(Long id, String donId, String title, String summary, String diseaseSlug,
                         String whoRegion, String url, OffsetDateTime publishedAt) {
        this.id = id;
        this.donId = donId;
        this.title = title;
        this.summary = summary;
        this.diseaseSlug = diseaseSlug;
        this.whoRegion = whoRegion;
        this.url = url;
        this.publishedAt = publishedAt;
    }

    public Long getId() { return id; }
    public String getDonId() { return donId; }
    public String getTitle() { return title; }
    public String getSummary() { return summary; }
    public String getDiseaseSlug() { return diseaseSlug; }
    public String getWhoRegion() { return whoRegion; }
    public String getUrl() { return url; }
    public OffsetDateTime getPublishedAt() { return publishedAt; }
    public OffsetDateTime getIngestedAt() { return ingestedAt; }
}
