package com.ghr.tracker;

import com.ghr.tracker.domain.Disease;
import com.ghr.tracker.repo.DiseaseRepository;
import com.ghr.tracker.service.CacheMaintenanceService;
import com.ghr.tracker.service.DiseaseService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Verifies the L1 (Caffeine) cache: a repeated read is served from cache, not the repository. */
@SpringBootTest
class CacheIT extends PostgresITBase {

    @MockitoBean DiseaseRepository diseaseRepository;
    @Autowired DiseaseService diseaseService;
    @Autowired CacheMaintenanceService cacheMaintenanceService;

    @Test
    void diseaseListSecondCallServedFromCache() {
        when(diseaseRepository.findAll(any(Sort.class)))
                .thenReturn(List.of(new Disease(1L, "mpox", "Mpox", "viral", null)));

        assertThat(diseaseService.list()).hasSize(1);
        assertThat(diseaseService.list()).hasSize(1);

        verify(diseaseRepository, times(1)).findAll(any(Sort.class));
    }

    @Test
    void evictAllForcesReloadFromRepository() {
        when(diseaseRepository.findAll(any(Sort.class)))
                .thenReturn(List.of(new Disease(1L, "mpox", "Mpox", "viral", null)));

        diseaseService.list();                  // miss -> repo (1)
        cacheMaintenanceService.evictAll();      // invalidate
        diseaseService.list();                  // miss again -> repo (2)

        verify(diseaseRepository, times(2)).findAll(any(Sort.class));
    }
}
