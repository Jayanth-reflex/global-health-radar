package com.ghr.tracker.config;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;

/**
 * Enables Spring's cache abstraction. The L1 (Caffeine) cache manager is autoconfigured from
 * {@code spring.cache.*}; an optional Redis L2 tier is layered on in {@code TwoTierCacheConfig}.
 */
@Configuration
@EnableCaching
public class CacheConfig {
}
