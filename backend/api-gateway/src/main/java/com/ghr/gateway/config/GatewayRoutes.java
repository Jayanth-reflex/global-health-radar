package com.ghr.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.server.mvc.filter.BeforeFilterFunctions;
import org.springframework.cloud.gateway.server.mvc.handler.GatewayRouterFunctions;
import org.springframework.cloud.gateway.server.mvc.handler.HandlerFunctions;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.function.RequestPredicates;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerResponse;

/**
 * Static edge routes. Public traffic under {@code /api/v1/**} is proxied to tracker-service.
 * No service discovery (ADR-0003): the target is a configured URI ({@code ghr.gateway.tracker-uri}).
 */
@Configuration
public class GatewayRoutes {

    @Bean
    public RouterFunction<ServerResponse> trackerRoute(
            @Value("${ghr.gateway.tracker-uri}") String trackerUri) {
        return GatewayRouterFunctions.route("tracker")
                .route(RequestPredicates.path("/api/v1/**"), HandlerFunctions.http())
                .before(BeforeFilterFunctions.uri(trackerUri))
                .build();
    }
}
