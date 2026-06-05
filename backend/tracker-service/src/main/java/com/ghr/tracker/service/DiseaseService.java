package com.ghr.tracker.service;

import com.ghr.common.error.ResourceNotFoundException;
import com.ghr.tracker.repo.DiseaseRepository;
import com.ghr.tracker.web.dto.DiseaseDto;
import com.ghr.tracker.web.mapper.DiseaseMapper;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DiseaseService {

    private final DiseaseRepository repository;
    private final DiseaseMapper mapper;

    public DiseaseService(DiseaseRepository repository, DiseaseMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Cacheable("diseases")
    public List<DiseaseDto> list() {
        return repository.findAll(Sort.by("slug")).stream().map(mapper::toDto).toList();
    }

    @Cacheable(value = "disease", key = "#slug")
    public DiseaseDto get(String slug) {
        return repository.findBySlug(slug)
                .map(mapper::toDto)
                .orElseThrow(() -> new ResourceNotFoundException("Disease not found: " + slug));
    }
}
