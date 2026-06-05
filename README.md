# Global Health Radar

> A worldwide, multi-disease tracker — interactive map, live outbreak feed, trends, and personal watchlists with alerts. Built as an enterprise-grade microservices system that runs single-instance and free.

**Status:** 🟢 Implemented — backend (4 microservices + shared lib) and Next.js frontend complete; `mvn -f backend verify` + `cd frontend && npm run build` green. Portable images (Jib) + compose/Caddy + CI (build · test · Trivy · Dependabot) in place. Cloud deploy is documented in the [runbook](docs/runbook.md) and runs when credentials are provided.

**Powered by open data:** Our World in Data · WHO Disease Outbreak News · WHO FluNet.

---

## Why this project

A deliberate, enterprise-grade rebuild of a global disease tracker — demonstrating correct microservices *patterns and discipline* (gateway, database-per-service, contract-first APIs, resilience, multi-level caching, transactional-outbox eventing, full test/CI pipeline, real OAuth2 auth) while staying **single-instance and free to host**. Scale-out concerns (multiple replicas, Kubernetes, service mesh, multi-region) are intentionally out of scope and documented as decisions, not gaps.

## Architecture at a glance

```
Next.js 16 (Vercel) ──┬─ login + realtime ─▶ Supabase Auth + Realtime
                      └─ RSC fetch (Bearer JWT)
                              │
                       api-gateway (Spring Cloud Gateway MVC, JWT/JWKS, CORS, rate-limit)
                              │  static routes
          ┌───────────────────┼───────────────────┐
   tracker-service      watchlist-service     ingestion-service
   (public reads,       (user data, JWT,      (scheduled ETL,
    Caffeine+Redis)      outbox consumer)      outbox producer)
          └───────────────────┴───────────────────┘
                              │
                Supabase Postgres 17 + PostGIS
            schemas: epi · outbreaks · app · ingestion
                              ▲
        ingestion pulls: OWID (daily) · WHO DON (hourly) · FluNet (weekly)
```

## Tech stack

| | |
|---|---|
| **Backend** | Java 25 · Spring Boot 4.0 · Spring Cloud 2025.1 · Maven multi-module · virtual threads |
| **Patterns** | API gateway · database-per-service · OpenAPI contract-first · Resilience4j · transactional outbox + Postgres queue · multi-level cache (Caffeine + Redis) |
| **Data** | Supabase (Postgres 17 + PostGIS + Auth + Realtime) |
| **Auth** | Supabase Auth (RS256 JWT) + Spring OAuth2 Resource Server (JWKS) |
| **Frontend** | Next.js 16 · React 19 · Tailwind v4 · shadcn/ui · MapLibre · Recharts |
| **Hosting** | Vercel (web) · Oracle Always-Free VM or Cloud Run (API, portable) · Supabase (data) |
| **Quality** | JUnit 5 · Testcontainers · WireMock · GitHub Actions CI · Dependabot/Trivy |

## Repository layout

```
backend/    Maven multi-module: common + api-gateway + ingestion/tracker/watchlist services
frontend/   Next.js 16 app
supabase/   migrations (per schema) + seed + local-stack config
infra/      docker-compose + Caddyfile + Jib config
docs/       specs/ + adr/   (design lives here)
```

## Documentation

- 📐 **[Design specification](docs/specs/2026-06-03-global-health-radar-design.md)**
- 🧭 **Architecture Decision Records** — [`docs/adr/`](docs/adr/)
- 🛠 **[Runbook](docs/runbook.md)** — local dev, images, Supabase prod, deploy, rollback, E2E
- 🗺 **Phased build plans** — [`docs/plans/`](docs/plans/)

## Getting started (local dev)

**Prerequisites:** JDK 25, Maven 3.9+, Docker, Supabase CLI, Node 24.

```bash
# 1. Start the Supabase local stack (Postgres + Auth + Realtime) and apply migrations
supabase start && supabase db reset

# 2. Build and test the backend (unit + Testcontainers ITs)
mvn -f backend/pom.xml verify

# 3. Run a service (tracker) — health: http://localhost:8081/actuator/health
mvn -f backend/pom.xml -pl tracker-service spring-boot:run

# 4. Frontend
cd frontend && npm install && cp .env.example .env.local && npm run dev
```

Full single-host stack (images + Redis + Caddy): `cd infra && cp .env.example .env && docker compose up -d`.
See the **[runbook](docs/runbook.md)** for deploy, [`docs/plans/`](docs/plans/) for the phased build, and [`docs/specs/`](docs/specs/) for the design.

## License

[MIT](LICENSE) for the source code. Disease data belongs to its providers under their own terms (WHO data is non-commercial + attribution) — see the `LICENSE` notice.
