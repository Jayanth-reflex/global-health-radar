# Global Health Radar — Design Specification

| | |
|---|---|
| **Status** | Draft — pending review |
| **Version** | 0.1.0 |
| **Date** | 2026-06-03 |
| **Author** | Jayanth-reflex |
| **Repo** | `global-health-radar` |

---

## 1. Overview & vision

**Global Health Radar** is a worldwide, multi-disease tracker. It ingests open epidemiological data and authoritative outbreak alerts, normalizes them, and presents an interactive world map, an outbreak feed, and per-disease/per-country trends. Signed-in users can watch diseases or countries and receive in-app alerts when new outbreaks match their watchlist.

The system is intentionally built as an **enterprise-grade microservices architecture** — gateway, database-per-service, contract-first APIs, resilience, multi-level caching, event-driven alerting via the transactional outbox pattern, and a full test/CI pipeline — while remaining **single-instance and free to host**. We deliberately demonstrate enterprise *patterns and discipline*, not horizontal *scale-out*. Every scale-out omission (multi-replica, service mesh, Kubernetes, multi-region) is a documented decision (see ADRs), not an oversight.

The project is also a deliberate counter-example to a prior COVID tracker (`world_disease_tracking_app`) whose security and wiring failed in instructive ways. Each of those failures has an explicit mitigation in §11.

## 2. Goals & non-goals

### Goals (v1)
- Track **multiple diseases globally** (not just COVID), from license-clean open sources.
- Four user-facing features: **world map**, **outbreak alert feed**, **trend charts**, **accounts + watchlist + alerts**.
- A clean, **enterprise-grade microservices** backend that a senior reviewer recognizes as correct.
- **Free** to run end-to-end (frontend on Vercel, backend on a free provider, Supabase as the data platform).
- **Portable** deployment (one set of Docker images runs on an Oracle Always-Free VM today or Cloud Run later).

### Non-goals (v1 — YAGNI)
- Horizontal scaling, multiple replicas/pods, autoscaling, Kubernetes, service mesh, multi-region.
- GraalVM native images (kept as a documented future option).
- Email/SMS/push notifications (in-app notifications only).
- Eureka service discovery and Spring Cloud Config Server (see [ADR-0003](../adr/0003-no-service-discovery-or-config-server.md)).
- gRPC, GDELT/Nextstrain/CDC data sources, i18n, mobile app, admin console.
- Genomic data (GISAID/outbreak.info genomics) — redistribution is legally prohibited.

## 3. Users & top journeys

| User | Journey |
|---|---|
| **Anonymous visitor** | Land on the map → pick a disease + metric → see choropleth → click a country → view trend chart. Browse the live outbreak feed. (All public, SEO-indexed.) |
| **Registered user** | Sign in (Supabase Auth) → add diseases/countries to a watchlist → receive in-app notifications when a new WHO outbreak matches → manage alert preferences. |

## 4. Architecture

### 4.1 Context (C4 L1)

```
        ┌──────────────┐        ┌──────────────────────────┐
        │   Visitor /  │  HTTPS │  Global Health Radar      │  HTTPS  ┌───────────────────┐
        │  Registered  ├───────▶│  (Next.js + Spring        ├────────▶│ External sources: │
        │     user     │        │   microservices)          │  pull   │ OWID · WHO DON ·  │
        └──────────────┘        └─────────────┬─────────────┘         │ WHO FluNet        │
                                              │                       └───────────────────┘
                                              │ SQL / Auth / Realtime
                                              ▼
                                   ┌────────────────────┐
                                   │ Supabase (Postgres │
                                   │ + Auth + Realtime) │
                                   └────────────────────┘
```

### 4.2 Containers (C4 L2)

```
   Next.js 16 (Vercel)
     │  login + client realtime ──────────────▶ Supabase Auth + Realtime
     │  RSC server-side fetch (Bearer JWT)
     ▼
  ┌──────────────────┐   validates JWT (Supabase JWKS), CORS, rate-limit,
  │   api-gateway    │   correlation-id, response-cache headers
  │ SC Gateway MVC   │
  └───────┬──────────┘   static routes (no discovery server)
          ├─────────────────────────┬─────────────────────────┐
          ▼                         ▼                          ▼
 ┌──────────────────┐     ┌──────────────────┐       ┌────────────────────┐
 │ tracker-service  │     │ watchlist-service│       │ ingestion-service  │
 │ public reads     │     │ user data (JWT)  │       │ scheduled ETL      │
 │ Caffeine+Redis   │     │ outbox consumer  │       │ outbox producer    │
 └────────┬─────────┘     └────────┬─────────┘       └─────────┬──────────┘
   read epi,outbreaks        owns app schema           writes epi,outbreaks,
          │                  (RLS) + queue              ingestion + outbox
          └──────────────────────┬──────────────────────────┘
                                 ▼
                   Supabase Postgres 17 + PostGIS
            schemas: epi · outbreaks · app · ingestion
                                 ▲
        ingestion pulls: OWID (daily) · WHO DON (hourly) · FluNet (weekly)
```

### 4.3 Service responsibilities

| Service | Responsibility | Owns | Reads | Inbound auth |
|---|---|---|---|---|
| **api-gateway** | Single entry point. Routing (static), JWT validation (Supabase JWKS), CORS lockdown, rate limiting, correlation-id injection, cache-control headers. | — | — | validates, forwards |
| **ingestion-service** | Scheduled ETL from 3 sources → normalize → idempotent upsert → write outbox events. No public API (internal trigger + Actuator only). | `ingestion`, writes `epi`, `outbreaks`, `outbox` | sources | internal/admin |
| **tracker-service** | Public read API: map/PostGIS aggregates, disease catalog, trends, outbreak feed. Multi-level cached. | — | `epi`, `outbreaks` (read-only role) | public |
| **watchlist-service** | User watchlist + alert prefs + notifications. Consumes outbox queue, matches outbreaks → watchlists → notifications. | `app` (RLS) + queue | `outbreaks` | Supabase JWT |
| **common** (library, not deployed) | Shared DTOs, error model (Problem Details), security (JWT→authorities converter), correlation-id filter, OpenAPI config, base test fixtures. | — | — | — |

### 4.4 Architectural principles
- **Database-per-service (logical):** one Supabase Postgres, one schema + one least-privilege role per service. No cross-service SQL — services integrate via HTTP APIs or outbox events. ([ADR-0002](../adr/0002-single-postgres-schema-per-service.md))
- **Stateless services:** all state in Postgres/Redis; any instance is disposable.
- **Contract-first:** every service publishes an OpenAPI 3 document; the gateway exposes versioned `/api/v1/**` routes.
- **No entity leakage:** controllers speak DTOs only; MapStruct maps entity↔DTO.

## 5. Technology stack

| Layer | Choice | Version (verified 2026-06-03) |
|---|---|---|
| Language | Java (LTS) | **25** |
| Framework | Spring Boot | **4.0.x** (GA 2025-11-20, Spring Framework 7) |
| Cloud libs | Spring Cloud | **2025.1 "Oakwood"** (modules 5.0.0) |
| Gateway | Spring Cloud Gateway **Server MVC** | (Oakwood) |
| Concurrency | Virtual threads | `spring.threads.virtual.enabled=true` |
| Build | Maven multi-module | 3.9+ |
| Inter-service | `@HttpExchange` HTTP Interface over RestClient | (Spring 7) — no OpenFeign |
| Resilience | Resilience4j | (Spring Cloud CircuitBreaker) |
| Caching | Spring Cache + **Caffeine** (L1) + **Redis/Upstash** (L2) | — |
| Mapping / validation | MapStruct + Jakarta Validation | — |
| API docs | springdoc-openapi | — |
| Observability | Actuator + Micrometer + structured JSON logs (Logback) | — |
| Messaging | Transactional Outbox + Postgres queue (pgmq / `LISTEN`/`NOTIFY`) | — |
| DB platform | Supabase — Postgres + PostGIS | **PG 17** |
| Auth | Supabase Auth (asymmetric **RS256** JWT) + Spring OAuth2 Resource Server (JWKS) | — |
| Realtime | Supabase Realtime (Broadcast for public, Postgres Changes + RLS for per-user) | — |
| Images | Jib (no Dockerfile needed) | — |
| Edge/TLS (VM) | Caddy | — |
| Frontend | Next.js / React | **16.2.x / 19.2** |
| | TypeScript | 5.x |
| | Tailwind CSS + shadcn/ui | **v4** |
| | Map | MapLibre GL via `react-map-gl` (no paid tiles) | maplibre 5.x / react-map-gl 8.x |
| | Charts | Recharts (+ ECharts only for dense panels) | recharts 3.x |
| | Supabase client | `@supabase/ssr` + `@supabase/supabase-js` | — |
| | Client cache | TanStack Query (only where client polling needed) | 5.x |
| Testing | JUnit 5, Testcontainers, WireMock, Spring Boot Test | — |
| CI/CD | GitHub Actions | — |
| Hosting | Vercel (frontend) · Oracle Always-Free VM **or** Cloud Run (backend, portable) · Supabase (data) | — |

## 6. Data sources & ingestion

### 6.1 Sources

| Source | Diseases | Access | License | Cadence |
|---|---|---|---|---|
| **Our World in Data** | mpox, cholera, measles, polio, influenza, COVID (extensible) | grapher CSV/JSON per dataset, no scraping | **CC BY 4.0** | daily |
| **WHO Disease Outbreak News** | all WHO-reported outbreaks, global | OData/JSON `who.int/api/news/diseaseoutbreaknews` | CC BY-NC-SA 3.0 IGO (non-commercial) | hourly poll |
| **WHO FluNet/FluID** | influenza + RSV + COVID, global | CSV download | WHO terms, attribution | weekly |

Source choices, exclusions (JHU dead, GISAID/ProMED non-redistributable), and licensing rationale: [ADR-0010](../adr/0010-data-sources.md).

### 6.2 Ingestion design
- **Scheduling:** Spring `@Scheduled` per source (OWID daily, WHO DON hourly, FluNet weekly). `spring.main.keep-alive=true` (virtual-thread daemon caveat).
- **Idempotency:** all writes are upserts keyed on natural keys (`metric`: disease+country+date+type+source; `outbreak_alert`: `don_id`). Re-running a job never duplicates.
- **Change detection:** per-source cursor + ETag/`If-Modified-Since` stored in `ingestion.source.cursor`; skip unchanged pulls.
- **Normalization:** a fixed **disease registry** (canonical slugs + categories) and **ISO-3166 country registry** map heterogeneous source labels to canonical entities. Unknown labels are quarantined, never silently coerced (lesson from the prior project's label drift).
- **Resilience:** Resilience4j circuit breaker + retry (exponential backoff) + timeout around every external call; on open circuit, the job degrades gracefully (logs, leaves last-known data intact).
- **Auditability:** every run writes a `ingestion.job_run` row (source, started/finished, status, rows upserted, error). Predictable and inspectable.
- **Eventing:** new/changed `outbreak_alert` rows write an `outbox` event in the **same transaction** (transactional outbox) for the alert pipeline (§9).

## 7. Data model

One Supabase Postgres; **schema-per-service**; PostGIS in `extensions`. Each service connects with its own least-privilege role via the **Supavisor session pooler** (port 5432, supports prepared statements → HikariCP works unmodified).

### `epi` — owned by ingestion (write), tracker (read-only)
| Table | Key columns |
|---|---|
| `country` | `id`, `iso3` (unique), `iso2`, `name`, `region`, `who_region`, `population`, `geom` (PostGIS geometry), `centroid` |
| `disease` | `id`, `slug` (unique), `name`, `category` (respiratory / vaccine-preventable / vector-borne / …), `description` |
| `metric` | `id`, `disease_id`, `country_id` (nullable = global), `date`, `metric_type` (cases/deaths/incidence/positivity), `value`, `per_capita`, `source`, `ingested_at` — **unique(`disease_id`,`country_id`,`date`,`metric_type`,`source`)** |
| `metric_latest` | materialized view: most-recent value per (disease, country, metric_type) — fast map rendering |

### `outbreaks` — owned by ingestion (write), tracker (read-only)
| Table | Key columns |
|---|---|
| `outbreak_alert` | `id`, `don_id` (unique), `title`, `summary`, `disease_slug`, `country_codes` (text[]), `who_region`, `url`, `published_at`, `ingested_at` |

### `app` — owned by watchlist (read/write), **RLS enabled**
| Table | Key columns | RLS |
|---|---|---|
| `profile` | `user_id` (uuid PK = Supabase `auth.users.id`), `display_name`, `created_at` | `user_id = auth.uid()` |
| `watchlist_item` | `id`, `user_id`, `target_type` (disease\|country), `target_ref`, `created_at` — unique(`user_id`,`target_type`,`target_ref`) | `user_id = auth.uid()` |
| `alert_pref` | `user_id`, `channel` (in_app), `enabled` | `user_id = auth.uid()` |
| `notification` | `id`, `user_id`, `type`, `title`, `body`, `link`, `outbreak_alert_id`, `read`, `created_at` | `user_id = auth.uid()` |

> **Authz model:** watchlist-service validates the Supabase JWT (resource server), extracts `sub`, and **scopes every query by `sub`** at the application layer — the JDBC path does not rely on `auth.uid()` (that is only populated on Supabase's own REST/Realtime path). RLS is enabled as **defense-in-depth** and to safely power the **client-side Realtime subscription** on `notification` (Postgres Changes filtered to the user's rows). ([ADR-0004](../adr/0004-supabase-auth-resource-server.md))

### `ingestion` — owned by ingestion-service
| Table | Key columns |
|---|---|
| `source` | `id`, `name`, `enabled`, `schedule_cron`, `last_run_at`, `last_status`, `cursor` (jsonb) |
| `job_run` | `id`, `source_id`, `started_at`, `finished_at`, `status`, `rows_upserted`, `error` |
| `outbox` | `id`, `aggregate_type`, `aggregate_id`, `event_type`, `payload` (jsonb), `created_at`, `processed_at` (null = pending) |

Migrations: each service owns its schema's migrations (Flyway), run by a dedicated migrator role over a direct connection. PostGIS + pgmq enabled via Supabase. ([ADR-0002](../adr/0002-single-postgres-schema-per-service.md))

## 8. API surface

All public traffic goes through the gateway under **`/api/v1`**. Each service publishes OpenAPI; responses are DTOs; errors are RFC 9457 Problem Details.

### tracker-service (public)
| Method | Path | Purpose |
|---|---|---|
| GET | `/api/v1/diseases` | disease catalog |
| GET | `/api/v1/diseases/{slug}` | disease detail |
| GET | `/api/v1/countries` | countries + geo metadata |
| GET | `/api/v1/map?disease={slug}&metric={type}&date=latest` | choropleth values per country (PostGIS) |
| GET | `/api/v1/trends?disease={slug}&country={iso3}&metric={type}&from=&to=` | time-series |
| GET | `/api/v1/outbreaks?disease=&region=&since=&page=&size=` | outbreak feed (paginated) |
| GET | `/api/v1/outbreaks/{id}` | outbreak detail |

### watchlist-service (JWT required, `/api/v1/me/**`)
| Method | Path | Purpose |
|---|---|---|
| GET / POST / DELETE | `/api/v1/me/watchlist[/{id}]` | list / add / remove watchlist items |
| GET | `/api/v1/me/notifications` | list notifications |
| POST | `/api/v1/me/notifications/{id}/read` | mark read |
| GET / PUT | `/api/v1/me/alert-prefs` | get / update preferences |

### ingestion-service (internal)
| Method | Path | Purpose |
|---|---|---|
| POST | `/internal/ingest/{source}` | manual trigger (admin-only, not exposed via gateway) |
| GET | `/actuator/health`, `/actuator/info` | probes |

Conventions: cursor/offset pagination (`page`,`size`), `Cache-Control`/`ETag` on public GETs, idempotency keys on user writes, consistent error envelope.

## 9. Eventing & alerts (transactional outbox)

```
ingestion-service                         watchlist-service
─────────────────                         ─────────────────
upsert outbreak_alert  ┐
write outbox row       ├─ one DB tx       poll/consume queue (pgmq) ─┐
                       ┘                                              │
relay: outbox → pgmq queue ───────────────────────────────────────▶ match outbreak.disease/countries
publish Realtime Broadcast (public feed)                             against app.watchlist_item
                                                                     │
                                                          insert app.notification rows
                                                                     │
                                          Supabase Realtime (Postgres Changes + RLS)
                                                                     ▼
                                                        Next.js client (per-user push)
```

- **Transactional outbox** guarantees the event is durably recorded atomically with the data write — no lost alerts even if the relay crashes.
- **Relay** moves unprocessed `outbox` rows into a **pgmq** queue (or `LISTEN`/`NOTIFY` for v1 simplicity), marks them processed.
- **Public live updates** (new outbreak, refreshed metrics) → **Supabase Realtime Broadcast** channel → frontend patches map/feed in place (no RLS needed; public data).
- **Per-user alerts** → `notification` rows → **Realtime Postgres Changes filtered by RLS** → only that user's client receives them.
- v1 delivers **in-app notifications only**; email/push are future channels behind `alert_pref.channel`. ([ADR-0005](../adr/0005-outbox-postgres-queue-eventing.md))

## 10. Caching strategy (multi-level)

| Level | Scope | Tech | TTL / policy |
|---|---|---|---|
| Edge/CDN | rendered pages + public API | Vercel + Next ISR / `Cache-Control` | minutes–hours (data is daily) |
| Client | query results | TanStack Query | stale-while-revalidate |
| **L1 app** | per-instance hot reads (map, trends, catalog, outbreak feed) | **Caffeine** via Spring Cache | short TTL, size-bounded |
| **L2 app** | cross-instance shared cache | **Redis (Upstash free)** | longer TTL |
| DB | precomputed aggregates | Postgres materialized view (`metric_latest`) | refreshed by ingestion |
| Ingestion | external pulls | ETag / cursor | conditional GET |

- **Pattern:** cache-aside via `@Cacheable`; one Spring Cache abstraction over Caffeine (L1) and Redis (L2) — switching/adding tiers is configuration, not code.
- **Invalidation:** after a successful ingest, ingestion emits a cache-invalidation signal; tracker evicts affected keys (`@CacheEvict`) — **event-driven eviction** plus TTL as a safety net.
- **Keys:** namespaced by resource + params (e.g., `map::{disease}:{metric}:latest`). ([ADR-0006](../adr/0006-caffeine-l1-redis-l2-caching.md))

## 11. Security baseline

Explicit, because the predecessor project failed nearly all of these. Every item is a hard requirement.

| Area | Standard |
|---|---|
| Secrets | **Never** in git. Env vars only; `.env` gitignored; `.env.example` documents keys. |
| Auth | Supabase Auth (no custom auth, no password storage). RS256 JWT validated locally at gateway + watchlist via **JWKS** (no shared secret). |
| Authorization | watchlist scopes all queries by JWT `sub`; RLS on `app.*` as defense-in-depth. No IDOR. |
| DB access | Least-privilege role per service; **never** the `service_role` (BYPASSRLS) from a service. |
| Transport | HTTPS everywhere (Caddy/Vercel/Supabase TLS). |
| CORS | Gateway allows only the known frontend origin(s); no `*`-with-credentials. |
| Input | Jakarta Validation on all inputs; reject-by-default. |
| Errors | RFC 9457 Problem Details; **no stack traces or internals** leaked. |
| Output | DTOs only; entities (and any secret-bearing field) never serialized. |
| Rate limiting | Gateway request rate limiter. |
| Supply chain | Dependabot + Trivy image scan in CI; no build artifacts/node_modules committed. |
| Audit | Security-relevant actions logged with correlation id (no tokens/PII in logs). |

## 12. Observability (lightweight)

- **Health/readiness:** Spring Boot Actuator (`/actuator/health` liveness+readiness groups).
- **Metrics:** Micrometer → Prometheus-format endpoint (scrape locally or via free Grafana Cloud later).
- **Logging:** structured **JSON** (Logback) with a **correlation id** injected at the gateway and propagated via MDC across services and into the outbox/queue. No tokens/PII.
- **Tracing:** deferred. Code uses Micrometer Observation so OpenTelemetry export can be switched on later without rework. ([ADR-0007](../adr/0007-lightweight-observability.md))

## 13. Enterprise patterns — included vs deliberately skipped

**Included:** edge gateway, database-per-service, contract-first OpenAPI + API versioning, DTO/mapper layers, RFC 9457 error model, Resilience4j (circuit breaker/retry/timeout/fallback), transactional outbox + queue, multi-level caching, structured logging + correlation ids, Actuator health/metrics, OAuth2 resource-server security, least-privilege data roles, idempotent writes, test pyramid, CI/CD with security scanning, ADRs + C4 docs.

**Deliberately skipped (documented decisions):** horizontal scaling / multiple replicas / autoscaling, Kubernetes, service mesh, multi-region, Eureka, Spring Cloud Config Server, gRPC, GraalVM native (v1), distributed tracing backend (v1), message broker (Postgres queue instead). Rationale in the ADRs — these are scale/ops concerns the project intentionally excludes, or tools that add cost/complexity without single-instance value.

## 14. Repository layout

```
global-health-radar/
├── backend/                       # Maven multi-module reactor
│   ├── pom.xml                    # parent: Java 25, Spring Boot 4.0, Spring Cloud 2025.1
│   ├── common/                    # shared DTOs, error model, security, correlation filter, OpenAPI
│   ├── api-gateway/
│   ├── ingestion-service/
│   ├── tracker-service/
│   └── watchlist-service/
├── frontend/                      # Next.js 16 (App Router, TS, Tailwind v4, shadcn/ui)
├── supabase/
│   ├── migrations/                # SQL per schema (epi, outbreaks, app, ingestion) + RLS + PostGIS + pgmq
│   ├── seed/                      # countries + geometry, disease catalog
│   └── config.toml                # Supabase CLI local stack
├── infra/
│   ├── docker-compose.yml         # all services + Redis + Caddy (portable)
│   ├── Caddyfile
│   └── <service>/                 # Jib config / runtime env per service
├── .github/workflows/ci.yml       # build + test + scan + image
├── docs/
│   ├── specs/                     # this document
│   └── adr/                       # architecture decision records
├── .gitignore
├── LICENSE
└── README.md
```

## 15. Local development

- **Data platform:** **Supabase CLI local stack** (Docker) — local Postgres + Auth + Realtime, no inactivity pause, free. Migrations + seed applied via the CLI.
- **Backend:** `mvn spring-boot:run` per service, or `docker compose up` for the full stack behind Caddy.
- **External sources:** **WireMock** stubs seeded with recorded fixtures → ingestion (and the whole app) runs fully offline/deterministically in dev and tests.
- **Frontend:** `next dev`, pointed at the local gateway; Supabase client pointed at the local stack.
- **Config:** per-service `.env` from `.env.example`; never committed.

## 16. Build & deployment (portable, free)

- **Images:** Jib builds OCI images from Maven (no Dockerfile, reproducible, ARM+x86).
- **Default target:** **Oracle Cloud Always-Free** ARM VM (4 OCPU / 24 GB) running `docker compose` (4 services + Redis + Caddy TLS). Always-on, no cold starts, cron-friendly. ([ADR-0008](../adr/0008-portable-deploy-free-hosting.md))
- **Alternative target:** **Cloud Run** (same images; add a GraalVM-native profile + Cloud Run Job for ingestion if/when chosen). Build-portable so the choice is deferred.
- **Frontend:** **Vercel** (free) — ISR + streaming RSC.
- **Data:** **Supabase** — local stack for dev; cloud **Pro (~$25/mo) or a keep-alive ping** for an always-on prod (Free pauses after 7 days idle).
- **Config/secrets:** 12-factor env vars per environment; secrets via the host's env/secret store.

## 17. Testing strategy (pyramid)

| Level | Tools | Covers |
|---|---|---|
| Unit | JUnit 5 + Mockito | domain logic, mappers, normalization, matchers |
| Slice | `@WebMvcTest`, `@DataJpaTest` | controllers (validation, error envelope), repositories |
| Integration | **Testcontainers** (real Postgres + PostGIS) | migrations, queries, outbox, RLS |
| External contract | **WireMock** | source connectors against recorded fixtures |
| Smoke/E2E | compose + a small script / Playwright | gateway → service → DB happy paths |

## 18. CI/CD (GitHub Actions)

`ci.yml`: checkout → set up JDK 25 + Node → `mvn verify` (unit+slice+Testcontainers) → frontend `lint`+`build` → **Dependabot** + **Trivy** image scan → build Jib images. Deploy job (manual/tagged) ships images to the chosen host. Branch protection on `main`.

## 19. Build sequence (phases → feeds the implementation plan)

1. **Foundation:** monorepo, parent POM, `common` library, gitignore, CI skeleton, Supabase local + base migrations (schemas, roles, PostGIS, pgmq).
2. **Ingestion + data model:** `epi`/`outbreaks`/`ingestion` schemas, OWID connector first (daily), then WHO DON (hourly) + FluNet (weekly); job audit; outbox producer; WireMock fixtures + Testcontainers tests.
3. **Tracker API + caching:** read endpoints (map/trends/catalog/outbreaks), DTOs, Problem Details, Caffeine+Redis, OpenAPI.
4. **Gateway:** static routes, JWT/JWKS, CORS, rate limit, correlation id, cache headers.
5. **Auth + watchlist + alerts:** Supabase Auth wiring, `app` schema + RLS, watchlist CRUD, outbox consumer + matcher, notifications + Realtime.
6. **Frontend:** map, outbreak feed, trends, auth, watchlist, notifications; ISR + realtime.
7. **Harden + deploy:** observability, security pass, full test pyramid, compose + Caddy, deploy to chosen host + Vercel + Supabase.

Detailed task breakdown lives in the implementation plan (next phase).

## 20. Open questions / future work
- Disease list for OWID v1 (proposed: mpox, cholera, measles, polio, influenza, COVID) — confirm during build.
- Distributed tracing backend (Grafana Cloud) — enable post-v1 if desired.
- GraalVM native profile + Cloud Run — enable if the deploy target switches.
- Additional channels (email/push) behind `alert_pref`.
- Additional sources (CDC Socrata for US depth, GDELT signal) — post-v1.

## 21. ADR index
- [ADR-0001 — Microservices decomposition](../adr/0001-microservices-decomposition.md)
- [ADR-0002 — Single Postgres, schema-per-service](../adr/0002-single-postgres-schema-per-service.md)
- [ADR-0003 — No service discovery or config server](../adr/0003-no-service-discovery-or-config-server.md)
- [ADR-0004 — Supabase Auth + OAuth2 resource server](../adr/0004-supabase-auth-resource-server.md)
- [ADR-0005 — Outbox + Postgres queue for eventing](../adr/0005-outbox-postgres-queue-eventing.md)
- [ADR-0006 — Caffeine L1 + Redis L2 caching](../adr/0006-caffeine-l1-redis-l2-caching.md)
- [ADR-0007 — Lightweight observability](../adr/0007-lightweight-observability.md)
- [ADR-0008 — Portable deploy, free hosting](../adr/0008-portable-deploy-free-hosting.md)
- [ADR-0009 — Java 25 + Spring Boot 4 + Spring Cloud 2025.1](../adr/0009-java25-springboot4.md)
- [ADR-0010 — Data sources](../adr/0010-data-sources.md)
