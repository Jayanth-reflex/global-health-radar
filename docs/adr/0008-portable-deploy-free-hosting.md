# ADR-0008: Portable deploy, free hosting

- **Status:** Accepted
- **Date:** 2026-06-03

## Context
The backend is four always-on JVM services + a scheduled ingestion job. Most free PaaS tiers sleep on idle or cap at 512 MB RAM (one JVM, not four); Railway/Fly.io removed real free tiers. We want free hosting without locking into one provider, and without committing to GraalVM native build complexity up front.

## Decision
Build **provider-portable** and **defer the host decision**:
- Package every service as an **OCI image via Jib** (no Dockerfile; ARM + x86).
- Run the stack with **docker-compose** (services + Redis + **Caddy** for automatic TLS) — runs anywhere.
- **Default target:** **Oracle Cloud Always-Free** ARM VM (4 OCPU / 24 GB) — always-on, no cold starts, trivial cron, comfortable RAM headroom for plain JVM.
- **Alternative:** **Cloud Run** (same images; add a GraalVM-native profile + a Cloud Run Job for ingestion if/when chosen).
- **Frontend:** Vercel (free). **Data:** Supabase (local stack for dev; Pro or keep-alive ping for always-on prod).
- Keep the code **12-factor** so the host is a configuration choice, not an architectural one.

## Consequences
- No vendor lock-in; the same artifacts deploy to a VM today or serverless later.
- Plain JVM keeps the build simple now; GraalVM native remains an opt-in optimization (see future work).
- Oracle's self-managed VM adds light sysadmin (one-time Caddy/TLS + GitHub Actions SSH deploy) and the known A1 capacity hunt — accepted as the price of free + always-on.
- Supabase Free pauses after 7 days idle → prod needs Pro (~$25/mo) or a keep-alive ping.
