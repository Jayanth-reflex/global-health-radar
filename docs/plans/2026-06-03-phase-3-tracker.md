# Phase 3 — Tracker API & caching (detailed plan)

> **Status:** ✅ complete (branch `phase-3-tracker`, full reactor `verify` green). Program roadmap: [implementation-roadmap.md](2026-06-03-implementation-roadmap.md) · Design §8 (API), §10 (caching): [design spec](../specs/2026-06-03-global-health-radar-design.md).

**Goal.** Turn `tracker-service` (today: health check only) into the public read API: disease catalog, countries, world-map choropleth, trends, outbreak feed — DTO/MapStruct layer, RFC 9457 errors, input validation, two-tier (Caffeine L1 + Redis L2) caching, OpenAPI docs, cache headers.

**Reads (read-only):** `epi.disease`, `epi.country`, `epi.metric`, `epi.metric_latest` (view), `outbreaks.outbreak_alert`. Owns no migrations — `ingestion-service` owns the schema; tracker runs `ddl-auto=validate` against it in prod.

## Architecture decisions for this phase

- **Entities (read-only):** `Disease`, `Country`, `OutbreakAlert` map the three real tables. `metric` / `metric_latest` are **not** entities — map/trends use native projections via `JdbcClient` (keeps `ddl-auto=validate` scoped to real tables, sidesteps view-validation quirks).
- **Test schema:** tracker carries **test-scoped** Flyway deps + `src/test/resources/db/migration/V1__read_schema.sql` (mirrors the epi/outbreaks contract it consumes). ITs enable Flyway; prod has no Flyway (read-only consumer) and validates against the live schema.
- **DTOs + MapStruct:** response DTOs live in `com.ghr.tracker.web.dto`; MapStruct maps entity→DTO. Projections (map/trends) carry straight to DTO.
- **Validation:** Jakarta Validation on query params; `common.GlobalExceptionHandler` extended to map validation + type-mismatch → 400 ProblemDetail (benefits every service).
- **Caching:** Spring Cache. `TwoTierCacheManager` = Caffeine (L1) + optional Redis (L2) behind one abstraction; L2 activates only when `ghr.cache.l2.enabled=true` + Redis configured. TTL on every cache; `@CacheEvict` mechanism + local trigger now, cross-service ingest signal wired in a later phase.
- **Paths:** tracker serves the full `/api/v1/**` paths; the gateway (Phase 4) forwards unchanged.

## Tasks (each: failing test → impl → `verify` green → conventional commit, no trailers)

- [x] **3.1 — Read entities + repositories + DTOs + MapStruct.**
  `Disease`, `Country`, `OutbreakAlert` entities (read-only); `DiseaseRepository` (+`findBySlug`), `CountryRepository`, `OutbreakAlertRepository`. `DiseaseDto`, `CountryDto`, `OutbreakDto`, `MapCellDto`, `TrendPointDto`, `PagedResponse<T>`. `DiseaseMapper`/`CountryMapper`/`OutbreakMapper` (MapStruct). **Tests:** mapper unit tests (entity→DTO field fidelity). POM: add data-jpa, validation, mapstruct(+processor), test-scoped flyway + testcontainers; `application.yml` (datasource, `ddl-auto=validate`, flyway off); test `V1__read_schema.sql`.

- [x] **3.2 — `GET /diseases`, `/diseases/{slug}`, `/countries`.**
  `DiseaseService`/`CountryService` + `CatalogController`. 404 (ProblemDetail) on unknown slug. **Tests:** Testcontainers IT seeding rows via `JdbcClient`, asserting JSON + 404 envelope.

- [x] **3.3 — `GET /map?disease=&metric=&date=latest`.**
  `MetricReadRepository` (JdbcClient) over `epi.metric_latest` joined to disease+country → `List<MapCellDto>` (per-country, excludes global). `MapService` + controller. **Test:** IT seeds metric rows, asserts choropleth cells + filtering by disease/metric.

- [x] **3.4 — `GET /trends?disease=&country=&metric=&from=&to=`.**
  Native time-series (country when `country` given, else global `country_id is null`), ordered by date. Validation: `disease`+`metric` required, `from<=to`. **Tests:** IT (series correct, country vs global), validation/400-envelope tests.

- [x] **3.5 — `GET /outbreaks`, `/outbreaks/{id}` (paginated).**
  `OutbreakService` with `Pageable` + optional filters (`disease`, `region`, `since`) → `PagedResponse<OutbreakDto>`. 404 on missing id. **Test:** IT seeds alerts, asserts page slice + filters + detail + 404.

- [x] **3.6 — Caffeine L1 (`@Cacheable`).**
  `spring-boot-starter-cache` + caffeine; `@EnableCaching`; `@Cacheable` on catalog/map/trends/outbreak reads with namespaced keys + TTL. **Test:** two service calls → repo hit once (mock repo, verify).

- [x] **3.7 — Redis L2 + two-tier abstraction (togglable).**
  `spring-boot-starter-data-redis`; `TwoTierCacheManager` (L1 Caffeine → L2 Redis); gated by `ghr.cache.l2.enabled`. **Test:** unit-test two-tier get/put/evict logic with stub caches; default profile stays L1-only.

- [x] **3.8 — `@CacheEvict` on ingest signal.**
  `CacheMaintenanceService` (`@CacheEvict(allEntries)`) + internal `POST /internal/cache/evict` trigger (cross-service wiring deferred to messaging phase). **Test:** populate cache → evict → next call hits repo again.

- [x] **3.9 — OpenAPI + `Cache-Control`/`ETag`.**
  springdoc-openapi-starter-webmvc-ui (`/v3/api-docs`, Swagger UI); OpenAPI info bean. `ShallowEtagHeaderFilter` + `Cache-Control` on public GETs. **Tests:** `/v3/api-docs` 200 + lists paths; public GET carries `Cache-Control` + `ETag`.

## Exit criteria
Every public endpoint serves data, cached, validated, documented; RFC 9457 errors; full reactor `verify` green (existing ~23 + new). Merge `phase-3-tracker` → `main`.

## Watch-outs (from Phase 2)
Name container ITs `*IT` (failsafe). `postgres:16-alpine`. Boot-4 per-tech autoconfig modules (`spring-boot-flyway` test-scoped here). Static `RestClient.builder()`. Jackson 3 = `tools.jackson`. MapStruct needs `annotationProcessorPaths` in the compiler plugin (spring-boot parent manages the plugin; add the processor path in tracker POM).
