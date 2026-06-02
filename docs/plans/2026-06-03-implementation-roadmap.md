# Global Health Radar — Implementation Roadmap

> **For agentic workers:** This is the program-level roadmap. Each phase has its own fully-detailed, executable plan in `docs/plans/` (written just-in-time, TDD, bite-sized). Start with [Phase 1](2026-06-03-phase-1-foundation.md).

**Goal:** Build the global disease tracker described in [the design spec](../specs/2026-06-03-global-health-radar-design.md) as a sequence of independently testable phases, each producing working software.

**Architecture:** Maven multi-module Spring Boot 4 backend (gateway + 3 services + `common`), Supabase data platform, Next.js 16 frontend. Enterprise patterns, single-instance, free-hosted.

**Tech Stack:** Java 25 · Spring Boot 4.0 · Spring Cloud 2025.1 · Supabase (Postgres 17 + PostGIS + Auth + Realtime) · Next.js 16 · MapLibre · Recharts · Docker/Jib · GitHub Actions.

---

## Phase sequence & dependencies

```
P1 Foundation ─▶ P2 Ingestion ─▶ P3 Tracker API+Cache ─▶ P4 Gateway ─┐
                      └──────────────────────────▶ P5 Auth+Watchlist+Alerts ─┤
                                                                             ├─▶ P6 Frontend ─▶ P7 Harden+Deploy
```

Each phase ends green (build + tests + CI) and is independently demoable. A phase's detailed plan is written when the previous phase completes (so it reflects real code, not guesses).

---

## Phase 1 — Foundation & scaffolding
**Depends on:** nothing. **Detailed plan:** [phase-1-foundation.md](2026-06-03-phase-1-foundation.md)

**Delivers:** monorepo build, Maven parent POM, `common` library (correlation-id filter + RFC 9457 error model, both tested), `tracker-service` booting with Actuator health, platform DB migration (PostGIS + pgmq + four schemas), GitHub Actions CI, `.env.example`.

**Exit criteria:** `mvn -f backend verify` green · `tracker-service` serves `/actuator/health` = UP · `supabase db reset` applies migration `0001` (four schemas present) · CI passes on push.

---

## Phase 2 — Data model & ingestion
**Depends on:** P1.

**Delivers:** `epi`/`outbreaks`/`ingestion` tables + JPA entities, the three source connectors (OWID daily, WHO DON hourly, FluNet weekly), scheduler, transactional-outbox producer, job-run audit, WireMock fixtures, Testcontainers integration tests.

**Tasks (each TDD):**
- 2.1 Flyway in `ingestion-service`; `epi` migration (`country` w/ PostGIS `geom`, `disease`, `metric` w/ unique natural key, `metric_latest` matview).
- 2.2 `outbreaks` migration (`outbreak_alert`); `ingestion` migration (`source`, `job_run`, `outbox`).
- 2.3 JPA entities + repositories; Testcontainers IT proving **idempotent upsert** on `metric` natural key.
- 2.4 Seed: ISO-3166 countries + simplified geometry + canonical disease catalog (loader + test).
- 2.5 OWID connector — `@HttpExchange` client + CSV parser → `metric` mapping (TDD against a recorded WireMock fixture).
- 2.6 OWID ingestion job — upsert + `job_run` audit + source cursor (IT).
- 2.7 WHO DON connector + job — OData JSON → `outbreak_alert` upsert by `don_id`; write `outbox` row in same tx (TDD + IT).
- 2.8 WHO FluNet connector + weekly job — CSV → `metric` (TDD).
- 2.9 `@Scheduled` wiring + Resilience4j (circuit breaker/retry/timeout) on every external call (+ `spring.main.keep-alive=true`).
- 2.10 Outbox relay → pgmq queue; mark processed (IT).

**Exit criteria:** running the jobs against WireMock fixtures populates `epi`/`outbreaks`; `outbox` rows produced; all ITs green.

---

## Phase 3 — Tracker API & caching
**Depends on:** P2.

**Delivers:** public read API (diseases, countries, map, trends, outbreaks), DTO/MapStruct layer, RFC 9457 errors, input validation, Caffeine L1 + Redis L2 caching, OpenAPI docs, cache headers.

**Tasks (each TDD):**
- 3.1 Response DTOs + MapStruct mappers (unit tests).
- 3.2 `GET /diseases`, `/diseases/{slug}`, `/countries` (`@WebMvcTest` + service tests).
- 3.3 `GET /map` — PostGIS-backed per-country aggregate (Testcontainers IT).
- 3.4 `GET /trends` — time-series with param validation (IT + validation/error-envelope tests).
- 3.5 `GET /outbreaks`, `/outbreaks/{id}` — paginated feed (IT).
- 3.6 Caffeine L1 via Spring Cache `@Cacheable` (cache-hit test).
- 3.7 Redis (Upstash) L2 config; two-tier behind one abstraction (test; togglable).
- 3.8 `@CacheEvict` hook fired on ingest-complete signal (eviction test).
- 3.9 springdoc OpenAPI + `Cache-Control`/`ETag` on public GETs.

**Exit criteria:** every public endpoint serves data, cached, documented; contract + IT green.

---

## Phase 4 — API Gateway
**Depends on:** P3.

**Delivers:** Spring Cloud Gateway (MVC) with static routes, Supabase JWT validation (JWKS), CORS lockdown, rate limiting, correlation-id propagation, cache-control passthrough.

**Tasks (each TDD):**
- 4.1 `api-gateway` module + static route to `tracker-service` (route IT).
- 4.2 OAuth2 resource server — JWKS validation config (IT: valid token passes, invalid/expired rejected; test JWKS via WireMock or local keypair).
- 4.3 Route security — public reads open, `/api/v1/me/**` requires auth (401 vs 200 tests).
- 4.4 CORS — only the configured frontend origin; no `*`+credentials (test).
- 4.5 Resilience4j + request rate limiter at the edge (test).
- 4.6 Correlation-id injection + propagation to downstream; cache-header passthrough.

**Exit criteria:** gateway fronts tracker; auth enforced on protected routes; CORS locked; rate limit active.

---

## Phase 5 — Auth, watchlist & alerts
**Depends on:** P4 and P2.

**Delivers:** `app` schema + RLS, `watchlist-service` (watchlist + alert prefs + notifications, JWT-scoped), outbox consumer + matcher, Realtime publication.

**Tasks (each TDD):**
- 5.1 `app` migration (`profile`, `watchlist_item`, `alert_pref`, `notification`) + RLS policies (`user_id = auth.uid()`) (IT).
- 5.2 `watchlist-service` skeleton + OAuth2 resource server + `sub` extraction (test).
- 5.3 Watchlist CRUD scoped by JWT `sub` — includes an explicit **IDOR test** (user A cannot read user B) (IT).
- 5.4 Alert-prefs get/update (IT).
- 5.5 Outbox/pgmq consumer + matcher (new outbreak → matching watchlists → `notification` rows), idempotent (IT).
- 5.6 Notifications endpoints + Realtime publish (in-app push) (IT).
- 5.7 Gateway routes `/api/v1/me/**` → `watchlist-service`.

**Exit criteria:** end-to-end alert pipeline (ingest outbreak → notification appears for watching user); IDOR blocked; ITs green.

---

## Phase 6 — Frontend
**Depends on:** P4 (public API) and P5 (user API).

**Delivers:** Next.js 16 app — auth, world map, outbreak feed, trends, watchlist, live notifications.

**Tasks:**
- 6.1 Next.js 16 scaffold (App Router, TS) + Tailwind v4 + `shadcn init`.
- 6.2 Supabase auth via `@supabase/ssr` — login/logout, session in cookies, `proxy.ts` (note: v16 renamed `middleware.ts`).
- 6.3 Server-side API client — RSC fetch to gateway, forward `Authorization: Bearer` from the Supabase session.
- 6.4 World map page — MapLibre choropleth (`react-map-gl/maplibre`), disease+metric selector.
- 6.5 Outbreak feed page — list + filters (disease/region/since), pagination.
- 6.6 Trends page — Recharts time-series; country/disease compare.
- 6.7 Watchlist UI — add/remove (guarded routes), reads `/api/v1/me/watchlist`.
- 6.8 Notifications — client `@supabase/supabase-js` Realtime subscription (RLS-filtered) + bell UI.
- 6.9 Rendering — ISR/`Cache-Control` for public pages, streaming RSC, SEO metadata.
- 6.10 Smoke tests (Playwright) for the core journeys.

**Exit criteria:** all four features work against the live backend; auth + watchlist + realtime notifications function; smoke tests green.

---

## Phase 7 — Harden & deploy
**Depends on:** all prior.

**Delivers:** observability, security pass, full test pyramid, images, compose+Caddy, live deployment, CI deploy.

**Tasks:**
- 7.1 Observability — Micrometer/Prometheus endpoint + structured JSON logging (Logback) with correlation id + Actuator readiness groups across services.
- 7.2 Security pass — verify CORS/rate-limit/secret-hygiene; add Dependabot + Trivy image scan to CI; confirm no secrets/artifacts tracked.
- 7.3 Jib image build config per service (ARM + x86).
- 7.4 `infra/docker-compose.yml` (4 services + Redis + Caddy) + `Caddyfile` (auto-TLS).
- 7.5 Supabase **prod** project — apply platform + service migrations; configure asymmetric JWT signing keys; set env.
- 7.6 Deploy — frontend → Vercel; backend → Oracle Always-Free VM (compose) **or** Cloud Run; document both; add a manual/tagged CI deploy job.
- 7.7 E2E smoke against the deployed environment; finalize README + runbook.

**Exit criteria:** the app is live and free, observable, with CI building/scanning images and a documented deploy.

---

## Conventions (all phases)
- **TDD:** failing test → minimal code → green → commit. Bite-sized steps.
- **Commits:** conventional-commit style, **no AI/co-author trailers** (see [`CLAUDE.md`](../../CLAUDE.md)).
- **No secrets/artifacts** committed. Env via `.env` (gitignored) from `.env.example`.
- **Tests:** JUnit 5 + Testcontainers (real Postgres/PostGIS) + WireMock (external sources) for backend; Playwright for frontend.
- **Each task** ends with a commit; each phase ends with CI green.
