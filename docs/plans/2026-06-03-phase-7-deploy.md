# Phase 7 — Harden & deploy (detailed plan)

> **Status:** ✅ complete (branch `phase-7-deploy`; reactor `verify` + frontend build green, Jib image + compose validated). Roadmap: [implementation-roadmap.md](2026-06-03-implementation-roadmap.md) · Design §11 (security), §12 (observability), §16 (deploy), §18 (CI/CD) · ADR-0007, ADR-0008.

**Goal.** Make the system observable, security-hardened, and deployable: metrics + structured logs, CI security scanning, portable Jib images, a compose+Caddy stack, and documented Vercel + backend deploys with a runbook.

## Verification in this sandbox
- **Verifiable here:** `mvn -f backend verify` (observability wiring + tests), `mvn -pl <svc> jib:buildTar` (image config builds a local tarball — no registry/daemon), `docker compose -f infra/docker-compose.yml config` (compose syntax), `cd frontend && npm run build`.
- **Not executable here (no creds/cloud):** real Supabase-prod provisioning, Vercel deploy, Oracle/Cloud Run deploy, live Playwright E2E. These are fully **documented** (runbook) and wired as **manual/gated CI jobs**; they run when credentials exist.

## Tasks

- [x] **7.1 Observability.** Add `micrometer-registry-prometheus` to the 4 services; expose `health,info,prometheus,metrics` + readiness/liveness groups; Boot 4 structured JSON logs (`logging.structured.format.console=ecs`) carrying the correlation id (already in MDC). **Verify:** reactor `verify`; tracker IT asserts `/actuator/prometheus` 200.
- [x] **7.2 Security pass + CI.** `.github/dependabot.yml` (maven + npm + github-actions). Extend `ci.yml`: a `frontend` job (`npm ci && npm run build`) and a **Trivy** filesystem scan. Re-confirm no secrets/artifacts tracked (`.env*` ignored, `!.env.example`). **Verify:** workflow YAML valid; grep shows no tracked secrets.
- [x] **7.3 Jib images.** Parent `pluginManagement` pins `jib-maven-plugin`; each service configures an image (base `eclipse-temurin:25-jre`, exposed port, ARM+x86 via manifest at push). **Verify:** `mvn -pl tracker-service -am jib:buildTar`.
- [x] **7.4 Compose + Caddy.** `infra/docker-compose.yml` (gateway, tracker, ingestion, watchlist, redis, caddy) + `infra/Caddyfile` (auto-TLS, proxy to gateway) + `infra/.env.example`. **Verify:** `docker compose -f infra/docker-compose.yml config`.
- [x] **7.5 Supabase prod.** `docs/runbook.md` section: create project, apply `supabase/migrations` + per-service Flyway, create least-privilege roles, configure RS256 JWT + JWKS URL, set env. (No service_role from services.)
- [x] **7.6 Deploy + CI deploy job.** `ci.yml` (or `deploy.yml`) `workflow_dispatch`/tag job: build+push Jib images (gated on registry secrets). Document Vercel (frontend) + Oracle Always-Free compose / Cloud Run (backend) in the runbook.
- [x] **7.7 README + runbook + E2E.** Rewrite README status (implemented), architecture, run/deploy. `docs/runbook.md` (local up, prod deploy, env matrix, rollback). Document running Playwright E2E against a deployed base URL.

## Exit criteria
Reactor `verify` + frontend build green; Jib image config builds; compose validates; Dependabot + Trivy in CI; runbook + README complete. Merge `phase-7-deploy` → `main`. (Live cloud deploy executes when creds are provided.)

## Watch-outs
Boot 4 structured logging is built-in (`logging.structured.format.*`) — no logstash dep. Jib base image must have a JRE 25 (`eclipse-temurin:25-jre`). Don't commit real env/secrets — only `*.example`. Keep services' DB roles least-privilege (never `service_role`).
