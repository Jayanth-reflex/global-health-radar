package com.ghr.tracker.web;

import com.ghr.tracker.service.CacheMaintenanceService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Internal, admin-only cache control. Not exposed through the public gateway; invoked after an
 * ingestion run to evict stale read caches (the automated ingest -> tracker signal is added with
 * the message queue in a later phase).
 */
@RestController
@RequestMapping("/internal/cache")
public class CacheMaintenanceController {

    private final CacheMaintenanceService cacheMaintenanceService;

    public CacheMaintenanceController(CacheMaintenanceService cacheMaintenanceService) {
        this.cacheMaintenanceService = cacheMaintenanceService;
    }

    @PostMapping("/evict")
    public ResponseEntity<Void> evict() {
        cacheMaintenanceService.evictAll();
        return ResponseEntity.noContent().build();
    }
}
