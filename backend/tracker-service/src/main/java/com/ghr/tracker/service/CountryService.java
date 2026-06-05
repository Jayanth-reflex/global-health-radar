package com.ghr.tracker.service;

import com.ghr.tracker.repo.CountryRepository;
import com.ghr.tracker.web.dto.CountryDto;
import com.ghr.tracker.web.mapper.CountryMapper;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CountryService {

    private final CountryRepository repository;
    private final CountryMapper mapper;

    public CountryService(CountryRepository repository, CountryMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Cacheable("countries")
    public List<CountryDto> list() {
        return repository.findAll(Sort.by("name")).stream().map(mapper::toDto).toList();
    }
}
