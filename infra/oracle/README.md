# Deploy the backend to Oracle Cloud Always-Free (free forever)

Runs the 4 services + Redis + Caddy on one **Ampere A1** VM (ARM, up to 4 OCPU / 24 GB — free
**forever**, no time-boxed credits). DB stays on **Supabase**, frontend on **Vercel**.

> Images are multi-arch (amd64 + arm64), so they run on A1 (ARM). Build/push from CI on a `v*` tag
> (`.github/workflows/deploy.yml`) or locally: `mvn -f backend/pom.xml -pl tracker-service,ingestion-service,api-gateway,watchlist-service jib:build -Djib.to.tags=v1.0.0`.

## 1. Oracle account (you, in a browser)
- https://www.oracle.com/cloud/free/ → sign up. A card is required for identity verification but
  **Always-Free resources are never charged** (don't upgrade to Pay-As-You-Go if you want zero risk).

## 2. Create the instance
1. **Compute → Instances → Create.** Shape: **Ampere (VM.Standard.A1.Flex)**, e.g. 2 OCPU / 12 GB
   (or up to 4/24 — all Always-Free). Image: **Ubuntu 22.04**.
   - If you hit "Out of capacity", retry, pick another Availability Domain, or another home region.
2. **Add SSH keys** (upload your public key).
3. **Advanced → user data:** paste `infra/oracle/cloud-init.yaml` (installs Docker/Compose, opens 80/443).
4. Create; note the **public IP**.

## 3. Open ports in the VCN (the common Oracle gotcha)
**Networking → VCN → the subnet → Security List → Add Ingress Rules:**
- `0.0.0.0/0` TCP **80** and **443** (Caddy / ACME)
- `<your-ip>/32` TCP **22** (SSH)

(The cloud-init already opened 80/443 in the instance's own iptables.)

## 4. Bring up the stack
```bash
# copy the stack files (repo is private — scp avoids needing a token on the VM)
scp infra/docker-compose.yml infra/Caddyfile infra/.env.example ubuntu@<public-ip>:/opt/ghr/

ssh ubuntu@<public-ip>
cd /opt/ghr
cp .env.example .env && vi .env        # Supabase DB role+URL, SUPABASE_JWKS_URI, GHR_CORS_ORIGINS, GHR_DOMAIN
docker login ghcr.io -u <github-user> -p <PAT-read:packages>   # or set the GHCR packages public
docker compose up -d
docker compose ps
```

## 5. DNS + TLS + frontend
- A record (e.g. `api.yourdomain.com`) → public IP; set `GHR_DOMAIN=api.yourdomain.com` in `.env`;
  `docker compose up -d` again → Caddy auto-issues TLS.
- Vercel: `NEXT_PUBLIC_API_BASE=https://api.yourdomain.com`, redeploy.

## 6. Update / rollback
```bash
docker compose pull && docker compose up -d        # roll forward
GHR_IMAGE_TAG=<prev-tag> docker compose up -d        # roll back
```
Always-Free has no spend to stop; to remove, terminate the instance in the console.
