package com.ghr.tracker;

import com.ghr.tracker.cache.TwoTierCache;
import org.junit.jupiter.api.Test;
import org.springframework.cache.Cache;
import org.springframework.cache.concurrent.ConcurrentMapCache;

import static org.assertj.core.api.Assertions.assertThat;

/** Unit tests for the two-tier (L1 over L2) cache logic, using in-memory stub tiers. */
class TwoTierCacheTest {

    private final Cache l1 = new ConcurrentMapCache("t");
    private final Cache l2 = new ConcurrentMapCache("t");
    private final TwoTierCache cache = new TwoTierCache(l1, l2);

    @Test
    void putWritesBothTiers() {
        cache.put("k", "v");
        assertThat(l1.get("k")).isNotNull();
        assertThat(l1.get("k").get()).isEqualTo("v");
        assertThat(l2.get("k")).isNotNull();
        assertThat(l2.get("k").get()).isEqualTo("v");
    }

    @Test
    void l2HitIsPromotedToL1() {
        l2.put("k", "v");           // value only in the shared tier
        assertThat(l1.get("k")).isNull();

        assertThat(cache.get("k").get()).isEqualTo("v");
        assertThat(l1.get("k")).as("L2 hit promoted into L1").isNotNull();
        assertThat(l1.get("k").get()).isEqualTo("v");
    }

    @Test
    void evictRemovesFromBothTiers() {
        cache.put("k", "v");
        cache.evict("k");
        assertThat(l1.get("k")).isNull();
        assertThat(l2.get("k")).isNull();
    }

    @Test
    void valueLoaderPopulatesBothTiersOnMiss() {
        String value = cache.get("k", () -> "loaded");
        assertThat(value).isEqualTo("loaded");
        assertThat(l1.get("k").get()).isEqualTo("loaded");
        assertThat(l2.get("k").get()).isEqualTo("loaded");
    }
}
