package com.ghr.tracker.config;

import com.ghr.tracker.cache.TwoTierCacheManager;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;
import org.springframework.data.redis.serializer.RedisSerializer;

import java.time.Duration;

/**
 * Layers a shared Redis (Upstash) L2 over the autoconfigured Caffeine L1, exposing both as one
 * primary {@link CacheManager}. Active only when {@code ghr.cache.l2.enabled=true} and a Redis
 * connection is configured; otherwise tracker runs L1-only with no Redis dependency at runtime.
 */
@Configuration
@ConditionalOnProperty(value = "ghr.cache.l2.enabled", havingValue = "true")
public class TwoTierCacheConfig {

    @Bean
    @Primary
    public CacheManager twoTierCacheManager(CaffeineCacheManager l1, RedisConnectionFactory connectionFactory) {
        RedisCacheConfiguration config = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(60))
                .serializeKeysWith(SerializationPair.fromSerializer(RedisSerializer.string()))
                .serializeValuesWith(SerializationPair.fromSerializer(RedisSerializer.json()));
        RedisCacheManager l2 = RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(config)
                .build();
        return new TwoTierCacheManager(l1, l2);
    }
}
