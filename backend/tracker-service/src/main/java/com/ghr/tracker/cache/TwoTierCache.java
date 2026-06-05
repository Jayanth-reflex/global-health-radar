package com.ghr.tracker.cache;

import org.springframework.cache.Cache;
import org.springframework.lang.Nullable;

import java.util.concurrent.Callable;

/**
 * A {@link Cache} that layers a fast per-instance L1 (Caffeine) over a shared L2 (Redis):
 * reads check L1 first, fall back to L2, and promote an L2 hit into L1; writes and evictions
 * apply to both tiers. Presented to Spring's cache abstraction as a single cache, so callers
 * (and {@code @Cacheable}) are unaware of the layering.
 */
public class TwoTierCache implements Cache {

    private final Cache l1;
    private final Cache l2;

    public TwoTierCache(Cache l1, Cache l2) {
        this.l1 = l1;
        this.l2 = l2;
    }

    @Override
    public String getName() {
        return l1.getName();
    }

    @Override
    public Object getNativeCache() {
        return l1.getNativeCache();
    }

    @Override
    @Nullable
    public ValueWrapper get(Object key) {
        ValueWrapper hit = l1.get(key);
        if (hit == null) {
            hit = l2.get(key);
            if (hit != null) {
                l1.put(key, hit.get());
            }
        }
        return hit;
    }

    @Override
    @Nullable
    public <T> T get(Object key, @Nullable Class<T> type) {
        ValueWrapper hit = get(key);
        if (hit == null) {
            return null;
        }
        Object value = hit.get();
        if (value != null && type != null && !type.isInstance(value)) {
            throw new IllegalStateException("Cached value is not of required type [" + type.getName() + "]: " + value);
        }
        return type != null ? type.cast(value) : uncheckedCast(value);
    }

    @Override
    @Nullable
    public <T> T get(Object key, Callable<T> valueLoader) {
        ValueWrapper hit = get(key);
        if (hit != null) {
            return uncheckedCast(hit.get());
        }
        T value;
        try {
            value = valueLoader.call();
        } catch (Exception ex) {
            throw new ValueRetrievalException(key, valueLoader, ex);
        }
        put(key, value);
        return value;
    }

    @Override
    public void put(Object key, @Nullable Object value) {
        l1.put(key, value);
        l2.put(key, value);
    }

    @Override
    @Nullable
    public ValueWrapper putIfAbsent(Object key, @Nullable Object value) {
        ValueWrapper existing = get(key);
        if (existing == null) {
            put(key, value);
        }
        return existing;
    }

    @Override
    public void evict(Object key) {
        l1.evict(key);
        l2.evict(key);
    }

    @Override
    public boolean evictIfPresent(Object key) {
        boolean l2Evicted = l2.evictIfPresent(key);
        boolean l1Evicted = l1.evictIfPresent(key);
        return l1Evicted || l2Evicted;
    }

    @Override
    public void clear() {
        l1.clear();
        l2.clear();
    }

    @Override
    public boolean invalidate() {
        boolean l2Invalidated = l2.invalidate();
        boolean l1Invalidated = l1.invalidate();
        return l1Invalidated || l2Invalidated;
    }

    @SuppressWarnings("unchecked")
    private static <T> T uncheckedCast(@Nullable Object value) {
        return (T) value;
    }
}
