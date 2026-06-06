#!/usr/bin/env bash
# =============================================================================
# Global Health Radar — backend bring-up on a Docker host (Oracle A1 / any VM)
# =============================================================================
# Run from the directory that holds docker-compose.yml, Caddyfile and .env:
#   scp infra/docker-compose.yml infra/Caddyfile infra/oracle/deploy.sh \
#       infra/.env.production  ubuntu@<vm-ip>:/opt/ghr/
#   ssh ubuntu@<vm-ip> 'cd /opt/ghr && mv .env.production .env && bash deploy.sh'
#
# Idempotent: re-running pulls newer images and recreates only changed services.
# =============================================================================
set -euo pipefail
cd "$(dirname "$0")"

# 1. Preconditions ------------------------------------------------------------
command -v docker >/dev/null || { echo "ERROR: docker not installed"; exit 1; }
docker compose version >/dev/null 2>&1 || { echo "ERROR: 'docker compose' v2 not available"; exit 1; }
[ -f docker-compose.yml ] || { echo "ERROR: docker-compose.yml not found in $(pwd)"; exit 1; }
[ -f .env ]              || { echo "ERROR: .env not found — copy .env.example to .env and fill it"; exit 1; }

# 2. GHCR login — ONLY needed if the ghr-* packages are still PRIVATE.
#    Either make them public on GHCR, or export GHCR_USER + GHCR_PAT (a token
#    with read:packages) before running this script.
if [ -n "${GHCR_PAT:-}" ]; then
  echo "==> docker login ghcr.io as ${GHCR_USER:?set GHCR_USER alongside GHCR_PAT}"
  printf '%s' "${GHCR_PAT}" | docker login ghcr.io -u "${GHCR_USER}" --password-stdin
fi

# 3. Pull + start -------------------------------------------------------------
echo "==> Pulling images"
docker compose pull
echo "==> Starting stack"
docker compose up -d
docker compose ps

# 4. Wait for the gateway to come up behind Caddy -----------------------------
#    Caddy reverse-proxies all paths to gateway:8080. With GHR_DOMAIN=localhost
#    Caddy serves internal (self-signed) TLS, so -k is expected on first boot.
echo "==> Waiting for gateway health (up to ~2 min while services boot + run Flyway)"
ok=""
for i in $(seq 1 40); do
  if curl -fsSk https://localhost/actuator/health >/dev/null 2>&1; then ok=1; break; fi
  sleep 3
done

if [ -n "$ok" ]; then
  echo "==> Gateway healthy:"
  curl -fsSk https://localhost/actuator/health; echo
else
  echo "WARN: gateway not healthy yet. Inspect logs:"
  echo "  docker compose logs --tail=80 gateway tracker ingestion watchlist"
  exit 1
fi

cat <<'NEXT'

==> Backend is up.
   - Caddy listens on :80 / :443. Point a DNS A record at this VM and set
     GHR_DOMAIN in .env to that hostname, then re-run: docker compose up -d
     (Caddy auto-issues a real Let's Encrypt cert).
   - The frontend's NEXT_PUBLIC_API_BASE must be https://<GHR_DOMAIN>.
   - Re-run supabase/bootstrap-prod.sql ONCE now (post-Flyway) so the
     app.notification table joins the supabase_realtime publication and the
     table-level grants finish applying.
NEXT
