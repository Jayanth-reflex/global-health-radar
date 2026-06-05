package com.ghr.tracker.cache;

import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.lang.Nullable;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Composes an L1 and an L2 {@link CacheManager} into per-name {@link TwoTierCache}s. If a name
 * exists in only one tier, that tier's cache is returned directly.
 */
public class TwoTierCacheManager implements CacheManager {

    private final CacheManager l1;
    private final CacheManager l2;

    public TwoTierCacheManager(CacheManager l1, CacheManager l2) {
        this.l1 = l1;
        this.l2 = l2;
    }

    @Override
    @Nullable
    public Cache getCache(String name) {
        Cache c1 = l1.getCache(name);
        Cache c2 = l2.getCache(name);
        if (c1 == null) {
            return c2;
        }
        if (c2 == null) {
            return c1;
        }
        return new TwoTierCache(c1, c2);
    }

    @Override
    public Set<String> getCacheNames() {
        Set<String> names = new LinkedHashSet<>(l1.getCacheNames());
        names.addAll(l2.getCacheNames());
        return names;
    }
}
