package com.ghr.tracker.web;

import com.ghr.tracker.service.CountryService;
import com.ghr.tracker.service.DiseaseService;
import com.ghr.tracker.web.dto.CountryDto;
import com.ghr.tracker.web.dto.DiseaseDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Public read API: disease catalog + country reference data. */
@RestController
@RequestMapping("/api/v1")
public class CatalogController {

    private final DiseaseService diseaseService;
    private final CountryService countryService;

    public CatalogController(DiseaseService diseaseService, CountryService countryService) {
        this.diseaseService = diseaseService;
        this.countryService = countryService;
    }

    @GetMapping("/diseases")
    public List<DiseaseDto> diseases() {
        return diseaseService.list();
    }

    @GetMapping("/diseases/{slug}")
    public DiseaseDto disease(@PathVariable String slug) {
        return diseaseService.get(slug);
    }

    @GetMapping("/countries")
    public List<CountryDto> countries() {
        return countryService.list();
    }
}
