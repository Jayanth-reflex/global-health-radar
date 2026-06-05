package com.ghr.gateway.config;

import com.ghr.gateway.ratelimit.RateLimitFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Registers the edge rate limiter on {@code /api/v1/*} ahead of the Spring Security filter chain,
 * so floods are rejected before authentication work.
 */
@Configuration
public class RateLimitConfig {

    // Spring Security's FilterChainProxy registers at order -100 (SecurityProperties
    // .DEFAULT_FILTER_ORDER); run the limiter just before it.
    private static final int BEFORE_SECURITY_ORDER = -110;

    @Bean
    public FilterRegistrationBean<RateLimitFilter> rateLimitFilter(
            @Value("${ghr.gateway.rate-limit.capacity}") double capacity,
            @Value("${ghr.gateway.rate-limit.refill-per-second}") double refillPerSecond) {
        FilterRegistrationBean<RateLimitFilter> registration =
                new FilterRegistrationBean<>(new RateLimitFilter(capacity, refillPerSecond));
        registration.addUrlPatterns("/api/v1/*");
        registration.setName("rateLimitFilter");
        registration.setOrder(BEFORE_SECURITY_ORDER);
        return registration;
    }
}
