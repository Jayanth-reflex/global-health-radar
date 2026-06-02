# ADR-0006: Caffeine L1 + Redis L2 caching

- **Status:** Accepted
- **Date:** 2026-06-03

## Context
Disease data changes daily, but the public read endpoints (map, trends, catalog, outbreak feed) are hit far more often than the data changes. Repeatedly hitting Postgres is wasteful. We want an enterprise multi-level caching strategy that still runs free and single-instance.

## Decision
Implement **two application cache tiers behind one Spring Cache abstraction**, plus edge/DB caching:
- **L1 — Caffeine** (in-JVM, size-bounded, short TTL): fastest, zero infra, correct for single-instance.
- **L2 — Redis** (Upstash free tier): cross-instance shared cache for when more than one instance runs.
- **Edge:** Vercel/ISR + `Cache-Control`/`ETag` on public GETs.
- **DB:** `metric_latest` materialized view for map rendering.
- **Pattern:** cache-aside (`@Cacheable`); keys namespaced by resource+params; **event-driven eviction** (`@CacheEvict` triggered after a successful ingest) with TTL as a safety net.

## Consequences
- Demonstrates multi-level/distributed caching and cache-invalidation discipline.
- L1-only is fully functional with no external dependency; L2 is config-only to enable/disable.
- One free external account (Upstash). If undesired, Caffeine-only is a one-line config fallback.
- Invalidation correctness depends on ingestion emitting eviction signals — covered by tests.
