package com.ghr.gateway.config;

import com.ghr.common.web.CorrelationIdFilter;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.server.mvc.filter.BeforeFilterFunctions;
import org.springframework.cloud.gateway.server.mvc.handler.GatewayRouterFunctions;
import org.springframework.cloud.gateway.server.mvc.handler.HandlerFunctions;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.function.RequestPredicates;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerRequest;
import org.springframework.web.servlet.function.ServerResponse;

import java.util.function.Function;

/**
 * Static edge routes. Public traffic under {@code /api/v1/**} is proxied to tracker-service; user
 * data under {@code /api/v1/me/**} to watchlist-service. No service discovery (ADR-0003): targets
 * are configured URIs. The correlation id (resolved by {@link CorrelationIdFilter}) is propagated
 * onto the proxied request so it reaches downstream services and their logs.
 */
@Configuration
public class GatewayRoutes {

    @Bean
    public RouterFunction<ServerResponse> apiRoutes(
            @Value("${ghr.gateway.tracker-uri}") String trackerUri,
            @Value("${ghr.gateway.watchlist-uri}") String watchlistUri) {
        // More specific /api/v1/me/** (watchlist-service) is matched before the general
        // /api/v1/** tracker route. First match wins.
        RouterFunction<ServerResponse> me = GatewayRouterFunctions.route("watchlist")
                .route(RequestPredicates.path("/api/v1/me/**"), HandlerFunctions.http())
                .before(BeforeFilterFunctions.uri(watchlistUri))
                .before(propagateCorrelationId())
                .build();
        RouterFunction<ServerResponse> tracker = GatewayRouterFunctions.route("tracker")
                .route(RequestPredicates.path("/api/v1/**"), HandlerFunctions.http())
                .before(BeforeFilterFunctions.uri(trackerUri))
                .before(propagateCorrelationId())
                .build();
        return me.and(tracker);
    }

    /** Adds the resolved correlation id to the proxied request when the inbound request lacks it. */
    private static Function<ServerRequest, ServerRequest> propagateCorrelationId() {
        return request -> {
            if (request.headers().firstHeader(CorrelationIdFilter.HEADER) != null) {
                return request; // client-supplied id is already forwarded
            }
            String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
            if (correlationId == null) {
                return request;
            }
            return ServerRequest.from(request)
                    .header(CorrelationIdFilter.HEADER, correlationId)
                    .build();
        };
    }
}
