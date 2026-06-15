package com.ghr.tracker.config;

import com.ghr.tracker.cache.TwoTierCacheManager;
import org.junit.jupiter.api.Test;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/**
 * Regression: when ghr.cache.l2.enabled=true the @Primary twoTierCacheManager makes Boot's cache
 * auto-config back off, so the config MUST build its own Caffeine L1 rather than inject one (the
 * earlier signature injected a non-existent CaffeineCacheManager and failed context startup).
 */
class TwoTierCacheConfigTest {

    @Test
    void buildsTwoTierManagerWithSelfBuiltCaffeineL1() {
        RedisConnectionFactory redis = mock(RedisConnectionFactory.class);

        CacheManager mgr = new TwoTierCacheConfig().twoTierCacheManager(
                "maximumSize=100,expireAfterWrite=10m", List.of("diseases", "map"), redis);

        assertThat(mgr).isInstanceOf(TwoTierCacheManager.class);
        // Would NPE if L1 were null (the original bug); both tiers resolve a named cache.
        assertThat(mgr.getCache("diseases")).isNotNull();
    }

    @Test
    void toleratesBlankCacheNamesAndSpec() {
        RedisConnectionFactory redis = mock(RedisConnectionFactory.class);

        CacheManager mgr = new TwoTierCacheConfig().twoTierCacheManager("", List.of(""), redis);

        assertThat(mgr).isInstanceOf(TwoTierCacheManager.class);
        // No fixed cache-names → Caffeine L1 creates caches on demand.
        assertThat(mgr.getCache("anything")).isNotNull();
    }
}
