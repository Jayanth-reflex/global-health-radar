package com.ghr.tracker.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** OpenAPI document metadata for the public tracker API (served at /v3/api-docs, UI at /swagger-ui). */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI trackerOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Global Health Radar — Tracker API")
                .version("v1")
                .description("""
                        Public read API for the Global Health Radar disease tracker: disease catalog,
                        country reference data, world-map choropleth, metric time-series, and the WHO
                        outbreak-alert feed. Responses are cached and carry Cache-Control/ETag headers.""")
                .license(new License().name("MIT")));
    }
}
