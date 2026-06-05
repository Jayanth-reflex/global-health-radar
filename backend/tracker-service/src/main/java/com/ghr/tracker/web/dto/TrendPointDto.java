package com.ghr.tracker.web.dto;

import java.time.LocalDate;

/** One point in a disease/country metric time-series. */
public record TrendPointDto(LocalDate date, Double value, Double perCapita) { }
