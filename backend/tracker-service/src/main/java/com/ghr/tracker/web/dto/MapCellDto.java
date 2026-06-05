package com.ghr.tracker.web.dto;

/** One choropleth cell: the latest value of a metric for a country. */
public record MapCellDto(String iso3, String country, Double value, Double perCapita) { }
