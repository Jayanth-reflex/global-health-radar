package com.ghr.tracker.service;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;

/**
 * Cache invalidation hook. {@link #evictAll()} clears every read cache and is invoked when fresh
 * data lands (today via the internal trigger endpoint; the ingestion -> tracker signal is wired
 * over the message queue in a later phase). TTL remains the backstop.
 */
@Service
public class CacheMaintenanceService {

    @Caching(evict = {
            @CacheEvict(cacheNames = "diseases", allEntries = true),
            @CacheEvict(cacheNames = "disease", allEntries = true),
            @CacheEvict(cacheNames = "countries", allEntries = true),
            @CacheEvict(cacheNames = "map", allEntries = true),
            @CacheEvict(cacheNames = "trends", allEntries = true),
            @CacheEvict(cacheNames = "outbreaks", allEntries = true),
            @CacheEvict(cacheNames = "outbreak", allEntries = true)
    })
    public void evictAll() {
        // Body intentionally empty: the @CacheEvict annotations clear all read caches.
    }
}
