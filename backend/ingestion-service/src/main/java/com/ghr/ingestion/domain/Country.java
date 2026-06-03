package com.ghr.ingestion.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(schema = "epi", name = "country")
public class Country {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String iso3;

    private String iso2;

    @Column(nullable = false)
    private String name;

    private String region;

    @Column(name = "who_region")
    private String whoRegion;

    private Long population;

    protected Country() { }

    public Country(String iso3, String iso2, String name) {
        this.iso3 = iso3;
        this.iso2 = iso2;
        this.name = name;
    }

    public Long getId() { return id; }
    public String getIso3() { return iso3; }
    public String getIso2() { return iso2; }
    public String getName() { return name; }
    public String getRegion() { return region; }
    public String getWhoRegion() { return whoRegion; }
    public Long getPopulation() { return population; }
}
