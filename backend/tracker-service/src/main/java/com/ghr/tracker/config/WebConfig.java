package com.ghr.tracker.config;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.filter.ShallowEtagHeaderFilter;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.mvc.WebContentInterceptor;

import java.time.Duration;

/**
 * HTTP caching for public reads: a {@code Cache-Control: public, max-age=...} header on every
 * {@code /api/v1/**} response (CDN/browser caching; data refreshes at most daily) plus a content
 * {@code ETag} via {@link ShallowEtagHeaderFilter} for conditional GETs (304 on If-None-Match).
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        WebContentInterceptor interceptor = new WebContentInterceptor();
        interceptor.addCacheMapping(
                CacheControl.maxAge(Duration.ofMinutes(5)).cachePublic(),
                "/api/v1/**");
        registry.addInterceptor(interceptor);
    }

    @Bean
    public FilterRegistrationBean<ShallowEtagHeaderFilter> etagFilter() {
        FilterRegistrationBean<ShallowEtagHeaderFilter> registration =
                new FilterRegistrationBean<>(new ShallowEtagHeaderFilter());
        registration.addUrlPatterns("/api/v1/*");
        registration.setName("etagFilter");
        return registration;
    }
}
