package com.ghr.tracker.service;

import com.ghr.tracker.repo.MetricReadRepository;
import com.ghr.tracker.web.dto.MapCellDto;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MapService {

    private final MetricReadRepository repository;

    public MapService(MetricReadRepository repository) {
        this.repository = repository;
    }

    /** Choropleth: latest value of {@code metric} per country for {@code disease}. */
    @Cacheable(value = "map", key = "#disease + ':' + #metric")
    public List<MapCellDto> latest(String disease, String metric) {
        return repository.findMapCells(disease, metric);
    }
}
