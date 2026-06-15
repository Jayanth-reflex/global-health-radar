# CLAUDE.md — project standing instructions

Project: **Global Health Radar** — enterprise-grade microservices global disease tracker (Next.js + Spring Boot 4 / Java 25 + Supabase). Design: [`docs/specs/2026-06-03-global-health-radar-design.md`](docs/specs/2026-06-03-global-health-radar-design.md). Decisions: [`docs/adr/`](docs/adr/).

## Commit & authorship rules (HARD RULES — non-negotiable)

1. **Never add AI/co-author trailers to commit messages.** Do NOT append `Co-Authored-By: Claude ...`, `Generated with ...`, or any AI-attribution line. This repository is **single-owner (Jayanth-reflex)** and its history must read as such.
2. **Never add AI attribution to PR descriptions, issues, or release notes.** Same reason.
3. **Author identity** on every commit: `Jayanth-reflex <jayanthreddy268.jr@gmail.com>`. Do not change the author/committer.
4. **Commit messages:** conventional-commit style (`type: subject`), imperative mood, concise body explaining *why*. Types: `feat`, `fix`, `docs`, `refactor`, `test`, `chore`, `build`, `ci`.

## Workflow rules

5. **Never commit secrets or build artifacts.** No `.env`, no `target/`, no `node_modules/`, no compiled classes/jars. (`.gitignore` enforces this — keep it current.)
6. **Branch off `main`** for changes; only commit/push when asked.
7. Keep the architecture aligned with the ADRs. If a change contradicts an ADR, write a new ADR superseding it rather than silently diverging.

---

## Project status (updated 2026-06-06)

- **Phase 1 — Foundation:** ✅ complete, merged to `main`. Maven multi-module (`ghr-parent` + `ghr-common` + `ghr-tracker`), correlation-id filter + RFC 9457 errors, tracker boots with Actuator health, Supabase platform migration `0001`, GitHub Actions CI.
- **Phase 2 — Data model & ingestion:** ✅ complete, merged to `main`; full reactor `verify` green (~23 tests).
  - ✅ 2.1 `ghr-ingestion` module + Flyway `V1` (epi/outbreaks/ingestion tables) + Testcontainers `MigrationIT`
  - ✅ 2.2 JPA entities (Country/Disease/Metric) + idempotent `metric` upsert (`on conflict`, `NULLS NOT DISTINCT`)
  - ✅ 2.3 disease catalog seed (`V2`)
  - ✅ 2.4 OWID CSV parser + `@HttpExchange` client + ingestion job (resolve/create country, idempotent upsert) + IT
  - ✅ 2.5 WHO DON connector + transactional outbox (alert + outbox written atomically) + IT
  - ✅ 2.6 FluNet connector + shared `CsvSupport` (DRY)
  - ✅ 2.7 scheduler (conditional `@Scheduled`) + Resilience4j circuit breakers on external fetches
  - ✅ 2.8 outbox→pgmq relay (drain + mark processed, at-least-once) + guarded queue migration
  - ✅ 2.9 internal on-demand ingest trigger endpoint
  - ✅ 2.10 full reactor `verify` green
- **Phase 3 — Tracker API & caching:** ✅ complete on branch `phase-3-tracker`; full reactor `verify` green (25 tracker tests). Public read API on `ghr-tracker` reading `epi`/`outbreaks` (read-only, `ddl-auto=validate`):
  - ✅ 3.1 read entities + repositories + DTOs + MapStruct mappers
  - ✅ 3.2 `GET /diseases`, `/diseases/{slug}`, `/countries` (404 ProblemDetail)
  - ✅ 3.3 `GET /map` choropleth from `epi.metric_latest` (JdbcClient)
  - ✅ 3.4 `GET /trends` time-series + parameter validation (extended `common` error handler → 400)
  - ✅ 3.5 `GET /outbreaks` paginated feed + `/outbreaks/{id}` (JpaSpecificationExecutor filters)
  - ✅ 3.6 Caffeine L1 cache (`@Cacheable`)
  - ✅ 3.7 optional Redis L2 behind a two-tier cache abstraction (`ghr.cache.l2.enabled`)
  - ✅ 3.8 cache eviction hook + internal `POST /internal/cache/evict`
  - ✅ 3.9 springdoc OpenAPI (`/v3/api-docs`) + `Cache-Control`/`ETag` on public GETs
- **Phase 4 — API Gateway:** ✅ complete on branch `phase-4-gateway`; full reactor `verify` green. `ghr-gateway` (Spring Cloud Gateway Server MVC, Oakwood 5.x):
  - ✅ 4.1 static routes `/api/v1/**` → tracker, `/api/v1/me/**` → watchlist (no discovery)
  - ✅ 4.2 OAuth2 resource server — Supabase RS256 JWT via JWKS (valid→forward, missing/expired/bad-sig→401)
  - ✅ 4.3 route authorization matrix (public reads open; `/me/**` + writes authenticated)
  - ✅ 4.4 CORS lockdown to configured origins (never `*`)
  - ✅ 4.5 per-IP token-bucket rate limiting → 429 ProblemDetail (runs before security)
  - ✅ 4.6 correlation-id propagation downstream + cache-header passthrough
- **Phase 5 — Auth, watchlist & alerts:** ✅ complete on branch `phase-5-watchlist`; full reactor `verify` green. `ghr-watchlist` (owns `app` schema):
  - ✅ 5.1 `app` schema (profile/watchlist_item/alert_pref/notification) + guarded RLS migration
  - ✅ 5.2/5.3 OAuth2 resource server (JWKS) + watchlist CRUD scoped by JWT `sub` + **IDOR** test
  - ✅ 5.4 alert-prefs get/update
  - ✅ 5.5 outbreak matcher (disease/country → idempotent notifications) + env-gated pgmq `AlertConsumer`
  - ✅ 5.6 notifications API (list + mark-read, scoped, IDOR); Realtime = client-side Supabase (Phase 6)
  - ✅ 5.7 gateway already routes `/api/v1/me/**` → `watchlist-uri` (8083)
- **Phase 6 — Frontend:** ✅ complete on branch `phase-6-frontend`; `npm run build` green. `frontend/` (Next.js 16.2 / React 19, App Router, Tailwind v4, shadcn):
  - ✅ 6.1 scaffold + layout/nav/footer + route stubs · 6.2 typed gateway API client (ISR + fallbacks)
  - ✅ 6.3 Supabase auth (`@supabase/ssr`) + Next-16 `proxy.ts` session guard + login + nav auth status
  - ✅ 6.4 world map (MapLibre choropleth, client-only) · 6.5 outbreak feed (filters + pagination) · 6.6 trends (Recharts)
  - ✅ 6.7 watchlist UI (bearer to `/api/v1/me/**`) · 6.8 realtime notifications bell (Supabase Postgres Changes)
  - ✅ 6.9 sitemap/robots/loading + ISR · 6.10 Playwright smoke specs (run in Phase 7)
- **Phase 7 — Harden & deploy:** ✅ complete on branch `phase-7-deploy`; reactor `verify` + frontend build green.
  - ✅ 7.1 Prometheus metrics + ECS structured logs + probes (all services) · 7.2 Dependabot + frontend CI job + Trivy
  - ✅ 7.3 Jib images per service (explicit `mainClass` — Jib 3.4.4 ASM can't read Java 25 bytecode) · 7.4 compose + Caddy
  - ✅ 7.5 Supabase-prod runbook · 7.6 `deploy.yml` (gated Jib push) + deploy docs · 7.7 README + `docs/runbook.md`
- **🎉 All 7 phases complete.** Backend (4 services + `common`) + Next.js frontend + infra + CI/CD. Live cloud deploy runs when Supabase/Vercel/registry creds are provided (see runbook).
- Specs: `docs/specs/` · Plans: `docs/plans/` · ADRs: `docs/adr/`.

### Frontend build/dev
- `cd frontend && npm install` then `npm run build` (typecheck + lint + compile — the CI/per-task gate) or `npm run dev`. Env from `frontend/.env.example` (`NEXT_PUBLIC_API_BASE`, Supabase URL/anon key). Node 24 present.
- Frontend is a separate npm project (not in the Maven reactor); it builds/deploys independently (Vercel).

## Build & dev environment (this machine)

- **JDK 25 lives at `~/jdks/jdk-25.0.3+9/Contents/Home`** — installed as a user-space Temurin tarball because Homebrew is owned by another user (`yogesh`) and `brew install` can't write without sudo. Resolve it per command:
  ```bash
  JAVA_HOME="$(ls -d ~/jdks/jdk-25*/Contents/Home | head -1)"
  ```
- **Testcontainers needs the Docker Desktop socket set explicitly** (there is no `/var/run/docker.sock` on this Mac):
  ```bash
  DOCKER_HOST="unix://$HOME/.docker/run/docker.sock"
  ```
- Build + test the backend:
  ```bash
  JAVA_HOME="$(ls -d ~/jdks/jdk-25*/Contents/Home | head -1)" \
  DOCKER_HOST="unix://$HOME/.docker/run/docker.sock" \
  mvn -f backend/pom.xml verify
  ```
- Local data platform: `supabase start` then `supabase db reset` (Docker required). Supabase CLI defaults the DB to `127.0.0.1:54322`.

## Stack gotchas (Spring Boot 4.0 / Testcontainers 2.0 — new, sparse docs)

- **Boot 4 splits autoconfiguration into per-tech modules.** Flyway needs `org.springframework.boot:spring-boot-flyway` on the classpath; `flyway-core` alone does NOT autoconfigure.
- **Boot 4 removed `TestRestTemplate`.** Use `RestClient` + `@LocalServerPort` (`org.springframework.boot.test.web.server.LocalServerPort`).
- **Testcontainers 2.0 renamed modules:** `org.testcontainers:testcontainers-postgresql`, `org.testcontainers:testcontainers-junit-jupiter` (the legacy class packages `org.testcontainers.containers.*` / `.junit.jupiter.*` still exist).
- **`*IT` tests run via failsafe** (bound in the parent POM); `*Test` via surefire. Name container-backed integration tests `*IT`.
- **Use `postgres:16-alpine` (arm64-native) in ITs.** `postgis/postgis` is amd64 and emulates slowly on Apple Silicon — PostGIS `geom` columns are deferred to a later migration so plain postgres suffices for now.
- **No default `RestClient.Builder` bean in Boot 4.** Build `@HttpExchange` clients with the static `RestClient.builder()` factory, not by injecting `RestClient.Builder`.
- **Boot 4 defaults to Jackson 3** — the managed `ObjectMapper` bean is `tools.jackson.databind.ObjectMapper` (NOT `com.fasterxml`). Its read/write methods throw unchecked `JacksonException`. (Jackson 2 is still on the classpath transitively.)
- **jsonb columns** map to a `String` field with `@JdbcTypeCode(SqlTypes.JSON)` + `@Column(columnDefinition = "jsonb")`.
- **Spring Cloud Gateway MVC (Oakwood 5.x):** artifact is **`spring-cloud-starter-gateway-server-webmvc`** (the 4.x `-mvc` name is gone); version is BOM-managed (module 5.0.1), not the `2025.1.0` train version. Java DSL: `GatewayRouterFunctions.route(id)` + `HandlerFunctions.http()` + target via `BeforeFilterFunctions.uri(...)` applied with `.before(...)`. Don't name the `@Bean` method after the `@Configuration` class (component name collision → `BeanDefinitionOverrideException`).
- **Boot 4 moved `SecurityProperties`** out of `org.springframework.boot.autoconfigure.security`; to order a filter before Spring Security, use the literal order `-110` (`DEFAULT_FILTER_ORDER` is `-100`) rather than importing the constant.
- **Jib + Java 25:** `jib-maven-plugin` 3.4.4 bundles an ASM that can't read major-version-69 (Java 25) bytecode during main-class auto-detection → set an explicit `<container><mainClass>` per service. The CLI goal `jib:buildTar`/`jib:build` runs on **every** reactor module in the build list (incl `common`); to validate one service, `mvn install -DskipTests` then `mvn -pl <svc> jib:buildTar` (no `-am`).
- **Next.js 16 frontend:** `middleware.ts` → **`proxy.ts`** (exported fn `proxy`, Node runtime). MapLibre is browser-only — load `MapView` via `next/dynamic` `ssr:false` from a client wrapper (can't use `ssr:false` in a Server Component). Supabase clients are env-guarded (`isSupabaseConfigured`) and created only in handlers/effects/requests so `next build` passes without Supabase env. `create-next-app` ignores `.env*` — add `!.env.example`.

---

## Resume / next steps (post-compaction handoff)

**Current state (2026-06-16): 🚀 PARTIALLY LIVE + backend END-TO-END VALIDATED against prod Supabase. Only the Oracle VM (user signup) remains. main `c6e74c5`, CI all-green.**

LIVE now:
- **Frontend → Vercel: https://global-health-radar.vercel.app** (project `global-health-radar`, team `jayanth-reflexs-projects`; framework=nextjs; protection OFF; Supabase auth wired; landing + `/login` render).
- **Supabase prod `tdicdycwskvyzwadkczu` (Mumbai/ap-south-1) — fully bootstrapped + MIGRATED + SEEDED.** All Flyway migrations already applied (ran the v0.1.x containers against it): schemas `epi`(4)/`outbreaks`(1)/`ingestion`(4)/`app`(5), seed catalog (6 diseases), pgmq queue `outbreak_events`, RLS policies, `app.notification` in `supabase_realtime`. Roles `ghr_ingest/ghr_tracker/ghr_app` (passwords in `infra/.env.production`) verified via the **session pooler `aws-1-ap-south-1.pooler.supabase.com:5432`** (direct `db.<ref>` is IPv6-only). JWKS = ES256.
  - ⚠️ **Free tier pauses after 7 days idle.** It paused once (had to Restore in dashboard). Once the Oracle backend runs continuously it stays active; otherwise Restore in the dashboard or add a keep-alive ping.
- **Images `v0.1.2` in GHCR (multi-arch):** `ghcr.io/jayanth-reflex/ghr-{tracker,ingestion,gateway,watchlist}:v0.1.2` (ES256 JWT + L2-cache fix). CI `deploy.yml` (tag `v*`) builds+pushes, 3× retry for GHCR 500s.

**Validated end-to-end (local containers → live Supabase):** all 4 services boot; full read path `caddy → gateway (public GET /api/v1/**) → tracker → Supabase` returns the disease catalog (HTTP 200). **5 real deploy bugs found+fixed:** (1) Supabase `postgres`≠superuser → `grant roles to postgres` for schema ownership; (2) `grant create on database` to ghr_ingest/ghr_app (Flyway `create schema if not exists` checks priv first); (3) `grant authenticated to ghr_app` so it can reference `auth.uid()` in RLS (postgres can't grant auth-schema USAGE); (4) tracker `TwoTierCacheConfig` built its Caffeine L1 explicitly (L2-enabled path never worked); (5) CI: CacheHeadersIT FK-order cleanup + trivy-action `@v0.36.0`.

Secrets (LIVE, gitignored): **`infra/.env.production`** = pooler URL + 3 role passwords + JWKS + CORS. scp to the VM as `.env`.

**What's LEFT — the backend host (only YOU: Oracle signup needs card + government ID + phone OTP). The DB is already migrated+seeded, so this is now just "run the containers":**
1. **Oracle:** Ampere **A1 (ARM)** Ubuntu VM (user-data `infra/oracle/cloud-init.yaml`); open 80/443 + your-IP/22 in the VCN. (`infra/oracle/README.md`.)
2. **Images access:** make the 4 GHCR packages **public**, OR set `GHCR_USER`+`GHCR_PAT` before `deploy.sh`.
3. **Stack:** `scp infra/{docker-compose.yml,Caddyfile,oracle/deploy.sh,.env.production}` → VM `/opt/ghr/`; `mv .env.production .env`; `bash deploy.sh`. Services connect to the already-migrated Supabase (Flyway no-ops) → boot → serve. ETL populates on schedule (OWID daily 03:00, WHO DON hourly, FluNet weekly).
4. **Point the frontend at the backend:** set `GHR_DOMAIN` to a DNS name on the VM (Caddy auto-TLS), update Vercel env `NEXT_PUBLIC_API_BASE=https://<that-domain>`, redeploy (`cd frontend && vercel deploy --prod`). `GHR_CORS_ORIGINS` already = the Vercel URL.

**Verify build still green:** `JAVA_HOME=… DOCKER_HOST=… mvn -f backend/pom.xml verify` ; `cd frontend && npm run build`.

Full deploy detail: [`docs/runbook.md`](docs/runbook.md) + [`infra/oracle/README.md`](infra/oracle/README.md). If continuing build work instead, all phase plans are in [`docs/plans/`](docs/plans/) (all ✅).

**Standing rules reminder:** TDD per task · conventional commits, **no AI/co-author trailers** · author `Jayanth-reflex <jayanthreddy268.jr@gmail.com>` · branch off `main`, ff-merge when green · never commit secrets/artifacts.
