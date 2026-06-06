# Global Health Radar — Runbook

Operational guide: local dev, building images, provisioning Supabase, deploying, and rolling back.

## 1. Local development

**Backend** (Java 25 + Docker for Testcontainers):
```bash
mvn -f backend/pom.xml verify          # build + unit + Testcontainers ITs
mvn -f backend/pom.xml -pl tracker-service spring-boot:run   # run one service
```
**Data platform:** `supabase start` then `supabase db reset` (applies `supabase/migrations`).

**Frontend** (Node 24):
```bash
cd frontend && npm install
cp .env.example .env.local   # set NEXT_PUBLIC_API_BASE + Supabase URL/anon key
npm run dev                  # or: npm run build
```

## 2. Build & push images (Jib, no Dockerfile)
```bash
# local tarball (no registry): mvn -pl tracker-service jib:buildTar
# build a service image to the local Docker daemon:
mvn -f backend/pom.xml -pl tracker-service jib:dockerBuild
# push all services to GHCR (CI does this on a v* tag — see .github/workflows/deploy.yml):
mvn -f backend/pom.xml -pl tracker-service,ingestion-service,api-gateway,watchlist-service \
    jib:build -Djib.to.tags=v1.0.0
```
Images: `ghcr.io/jayanth-reflex/ghr-{gateway,tracker,ingestion,watchlist}`. **`v0.1.0` is published** (multi-arch amd64+arm64). `deploy.yml` retries the push 3× for transient GHCR 500s. On the host, pin `GHR_IMAGE_TAG=v0.1.0` in `.env`. If the GHCR packages are private, the host needs `docker login ghcr.io` (or set the packages public).

## 3. Supabase (prod)
1. Create a Supabase project (Pro tier, or Free + a keep-alive ping — Free pauses after 7 days idle).
2. **Extensions:** enable `postgis` and `pgmq` (and create the `outbreak_events` queue — the ingestion migration does this where pgmq exists).
3. **Migrations:** apply `supabase/migrations` (platform: extensions, schemas, roles) then each service's Flyway migrations run on first boot (ingestion owns `epi`/`outbreaks`/`ingestion`; watchlist owns `app`). The guarded RLS migration enables `app.*` policies (`auth.uid()`).
4. **Roles (least privilege — never `service_role` from a service):**
   - `ghr_ingest` — read/write `epi`,`outbreaks`,`ingestion`; execute `pgmq`.
   - `ghr_tracker` — read-only `epi`,`outbreaks`.
   - `ghr_app` (watchlist) — read/write `app`; read `outbreaks`; consume `pgmq`. Owns `app.*` so it can operate under RLS.
5. **Auth / JWT:** Supabase issues RS256 JWTs; set each service's `SUPABASE_JWKS_URI` to `https://<project>.supabase.co/auth/v1/.well-known/jwks.json` (no shared secret).
6. **Realtime:** add `app.notification` to the `supabase_realtime` publication so the client bell receives RLS-filtered Postgres Changes.

## 4. Deploy

### Frontend → Vercel
Connect the repo, set root to `frontend/`. Env: `NEXT_PUBLIC_API_BASE` (gateway URL), `NEXT_PUBLIC_SUPABASE_URL`, `NEXT_PUBLIC_SUPABASE_ANON_KEY`, `NEXT_PUBLIC_SITE_URL`. Vercel auto-deploys on push (ISR + streaming RSC).

### Backend → Oracle Cloud Always-Free VM (default — free *forever*)
Full steps in **[`infra/oracle/README.md`](../infra/oracle/README.md)**. Summary: create an Ampere **A1**
(ARM) Ubuntu VM with `infra/oracle/cloud-init.yaml` as user-data (installs Docker/Compose, opens
80/443), open 80/443 + your-IP/22 in the VCN security list, then:
```bash
scp infra/docker-compose.yml infra/Caddyfile infra/.env.example ubuntu@<ip>:/opt/ghr/
ssh ubuntu@<ip> && cd /opt/ghr
cp .env.example .env && vi .env          # DB URL/role, JWKS, CORS origin, GHR_DOMAIN
docker login ghcr.io -u <user> -p <PAT>  # or make the GHCR packages public
docker compose up -d
```
Images are multi-arch (amd64 + arm64) so they run on A1. Caddy terminates TLS and proxies to the
gateway; point a DNS A record at the VM and set `GHR_DOMAIN`.

### Backend → Cloud Run (alternative)
Deploy each image as a Cloud Run service (same Jib images). Run ingestion as a Cloud Run Job on a schedule instead of `GHR_INGESTION_SCHEDULING_ENABLED`. Set the same env vars.

## 5. Environment matrix
| Var | Services | Purpose |
|---|---|---|
| `GHR_DB_URL` / `GHR_DB_USER` / `GHR_DB_PASSWORD` | tracker, ingestion, watchlist | Supabase Postgres (least-privilege role) |
| `SUPABASE_JWKS_URI` | gateway, watchlist | RS256 JWT validation |
| `GHR_CORS_ORIGINS` | gateway | allowed frontend origin(s) |
| `GHR_TRACKER_URI` / `GHR_WATCHLIST_URI` | gateway | downstream routes |
| `GHR_CACHE_L2_ENABLED` + `SPRING_DATA_REDIS_HOST` | tracker | enable Redis L2 |
| `GHR_INGESTION_SCHEDULING_ENABLED` | ingestion | enable scheduled ETL |
| `GHR_ALERTS_CONSUMER_ENABLED` | watchlist | enable pgmq consumer |
| `NEXT_PUBLIC_API_BASE` / `NEXT_PUBLIC_SUPABASE_*` | frontend | gateway + Supabase |

## 6. Rollback
- **Backend:** redeploy the previous tag — `GHR_IMAGE_TAG=<prev> docker compose up -d` (or revert the Cloud Run revision).
- **Frontend:** Vercel → promote the previous deployment.
- **DB:** migrations are forward-only; never drop columns in a release without a backup. Take a Supabase backup before applying new migrations.

## 7. Smoke / E2E
```bash
cd frontend && E2E_BASE_URL=https://<deployed-frontend> npx playwright install --with-deps && npm run test:e2e
```
Manual: `GET /actuator/health` on each service = `UP`; `GET <gateway>/api/v1/diseases` returns data; sign in → add a watchlist item → ingest an outbreak → notification appears.

## 8. Observability
- Metrics: `GET /actuator/prometheus` per service (scrape with Prometheus / Grafana Cloud).
- Logs: structured ECS JSON with a correlation id (`X-Correlation-Id`) propagated edge → services.
- Health: `/actuator/health` with liveness/readiness groups.
