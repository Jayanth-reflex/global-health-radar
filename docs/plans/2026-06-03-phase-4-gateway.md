# Phase 4 — API Gateway (detailed plan)

> **Status:** ✅ complete (branch `phase-4-gateway`, full reactor `verify` green). Roadmap: [implementation-roadmap.md](2026-06-03-implementation-roadmap.md) · Design §4.3, §8, §11 · ADR-0003 (no discovery/config server), ADR-0004 (Supabase Auth resource server).

**Goal.** A single edge: **Spring Cloud Gateway Server MVC** fronting `tracker-service` with static routes, Supabase **JWT validation via JWKS** (public reads open, `/api/v1/me/**` authenticated), CORS lockdown, edge rate limiting, correlation-id propagation, and cache-header passthrough.

## Verified facts (probed, not assumed)
- Artifact: **`org.springframework.cloud:spring-cloud-starter-gateway-server-webmvc`** (module **5.0.1**, managed by the `spring-cloud-dependencies:2025.1.0` BOM). The `-mvc` name from 4.x is gone.
- Resource server: **`org.springframework.boot:spring-boot-starter-oauth2-resource-server`** (Boot-managed) — brings Nimbus (`nimbus-jose-jwt`) for JWKS + test token signing.
- MVC gateway DSL: `GatewayRouterFunctions.route(id)` → `RouterFunctions.Builder`; handler `HandlerFunctions.http()`; target via `BeforeFilterFunctions.uri(String)` applied with `.before(...)`; predicate `org.springframework.web.servlet.function.RequestPredicates.path("/api/v1/**")`.

## Decisions
- **Java RouterFunction config** (not YAML) — explicit, version-stable, testable; avoids guessing the 5.0 YAML namespace.
- **Downstream stub for ITs**: a JDK `com.sun.net.httpserver.HttpServer` (no WireMock dep) that records the inbound proxied request and returns canned responses; route URI pointed at it via `@DynamicPropertySource`. Security ITs add a JWKS stub + Nimbus-signed tokens (local RSA keypair).
- **Rate limiting**: a per-client-IP token-bucket `OncePerRequestFilter` (in-memory; single-instance per ADR-0001/0003) → 429 RFC 9457 ProblemDetail. No Redis at the edge.
- **Correlation id**: reuse `common` `CorrelationIdFilter`; a gateway before-filter copies the resolved id onto the proxied request so it reaches downstream.
- Gateway owns no DB. Port 8080. `tracker-service` stays 8081.

## Tasks (each: failing test → impl → `verify` green → conventional commit, no trailers)

- [x] **4.1 — Module + static route.** `api-gateway` pom + `GatewayApplication` + route `/api/v1/**` → `${ghr.gateway.tracker-uri}` via `http()`/`uri()`. **Test:** route IT — JDK HttpServer downstream, `GET /api/v1/diseases` through gateway returns the stub's 200 body.
- [x] **4.2 — OAuth2 resource server (JWKS).** `SecurityConfig` (stateless, csrf off) + `jwk-set-uri`. **Test:** local RSA keypair + JWKS stub; valid RS256 token on a protected path → forwarded 200; missing/expired/bad-signature → 401.
- [x] **4.3 — Route security matrix.** Public reads (`/api/v1/diseases|countries|map|trends|outbreaks/**`) open without a token; `/api/v1/me/**` requires auth; actuator + `/v3/api-docs` open. **Test:** 200 vs 401 matrix.
- [x] **4.4 — CORS lockdown.** Allow only configured frontend origin(s); no `*`+credentials. **Test:** preflight OPTIONS from allowed origin → ACAO echoed; disallowed origin → no ACAO.
- [x] **4.5 — Edge rate limiting.** Per-IP token-bucket filter → 429 ProblemDetail when exceeded. **Test:** burst beyond capacity → 429; under capacity → pass.
- [x] **4.6 — Correlation-id propagation + cache passthrough.** Gateway injects/propagates `X-Correlation-Id` to downstream; response retains downstream `Cache-Control`/`ETag`. **Test:** stub asserts it received the id; gateway response carries id + downstream cache headers.

## Exit criteria
Gateway fronts tracker; JWT enforced on protected routes (open on public); CORS locked; rate limit active; correlation id propagated; full reactor `verify` green. Merge `phase-4-gateway` → `main`.

## Watch-outs
Name container/server ITs `*IT` (failsafe). Gateway is servlet MVC → Spring Security servlet `SecurityFilterChain`. `http()` reads the target URI from the request attribute set by `BeforeFilterFunctions.uri(...)` — apply it via `.before(...)` on the builder. Add `api-gateway` to the parent `<modules>`.
