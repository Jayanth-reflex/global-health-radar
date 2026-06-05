package com.ghr.tracker.web;

import com.ghr.tracker.service.TrendService;
import com.ghr.tracker.web.dto.TrendPointDto;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/** Public read API: per-disease/per-country metric time-series. */
@RestController
@RequestMapping("/api/v1")
public class TrendController {

    private final TrendService trendService;

    public TrendController(TrendService trendService) {
        this.trendService = trendService;
    }

    @GetMapping("/trends")
    public List<TrendPointDto> trends(
            @RequestParam String disease,
            @RequestParam String metric,
            @RequestParam(required = false) String country,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return trendService.trends(disease, metric, country, from, to);
    }
}
