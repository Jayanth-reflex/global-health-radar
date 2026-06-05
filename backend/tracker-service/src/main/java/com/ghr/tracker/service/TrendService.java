package com.ghr.tracker.service;

import com.ghr.common.error.BadRequestException;
import com.ghr.tracker.repo.MetricReadRepository;
import com.ghr.tracker.web.dto.TrendPointDto;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class TrendService {

    private final MetricReadRepository repository;

    public TrendService(MetricReadRepository repository) {
        this.repository = repository;
    }

    /**
     * Time-series for a disease/metric. {@code country} (ISO3) is optional; when omitted the
     * global series is returned. Validates that {@code from} is on or before {@code to}.
     */
    @Cacheable(value = "trends",
            key = "#disease + ':' + #metric + ':' + (#country ?: 'GLOBAL') + ':' + #from + ':' + #to")
    public List<TrendPointDto> trends(String disease, String metric, String country,
                                      LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            throw new BadRequestException("'from' must be on or before 'to'");
        }
        return repository.findTrends(disease, metric, country, from, to);
    }
}
