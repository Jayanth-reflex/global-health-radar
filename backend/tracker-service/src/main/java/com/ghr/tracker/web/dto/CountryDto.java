package com.ghr.tracker.web.dto;

/** Public country + geo-metadata representation. */
public record CountryDto(String iso3, String iso2, String name,
                         String region, String whoRegion, Long population) { }
