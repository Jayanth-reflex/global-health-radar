package com.ghr.tracker.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Read-only view of {@code epi.disease} (owned/written by ingestion-service). */
@Entity
@Table(schema = "epi", name = "disease")
public class Disease {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String slug;

    @Column(nullable = false)
    private String name;

    private String category;
    private String description;

    protected Disease() { }

    public Disease(Long id, String slug, String name, String category, String description) {
        this.id = id;
        this.slug = slug;
        this.name = name;
        this.category = category;
        this.description = description;
    }

    public Long getId() { return id; }
    public String getSlug() { return slug; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public String getDescription() { return description; }
}
