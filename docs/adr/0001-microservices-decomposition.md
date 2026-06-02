# ADR-0001: Microservices decomposition

- **Status:** Accepted
- **Date:** 2026-06-03

## Context
The system tracks global diseases with four features (map, outbreak feed, trends, accounts+watchlist+alerts). The goal is an enterprise-grade microservices architecture that stays single-instance and free to host. We must choose service boundaries that are cohesive, independently deployable, and integrate without sharing databases.

## Decision
Decompose into an **API gateway + three business services + a shared library**, with authentication delegated to Supabase Auth:
- **api-gateway** — edge concerns (routing, JWT validation, CORS, rate limit, correlation id, cache headers).
- **ingestion-service** — scheduled ETL from external sources → write side of `epi`/`outbreaks`; outbox producer; no public API.
- **tracker-service** — public read side (map, catalog, trends, outbreak feed); cached.
- **watchlist-service** — user data (watchlist, prefs, notifications); outbox consumer/alert matcher; JWT-protected.
- **common** — shared DTOs, error model, security, OpenAPI, correlation filter (library, not deployed).

Boundaries follow read/write and trust separation: ingestion (write/untrusted external I/O), tracker (public read), watchlist (authenticated user state). Services integrate via HTTP and the outbox event stream, never via shared SQL.

## Consequences
- Clear ownership and blast-radius isolation; each service is independently testable and deployable.
- Authentication is not a service we build — Supabase Auth removes an entire failure class.
- Four deployables (gateway + 3) fit comfortably on one free always-on VM.
- A read/write split (ingestion writes, tracker reads the same schemas) means `epi`/`outbreaks` are shared at the role level (writer vs read-only) — accepted as a pragmatic CQRS-lite split; see [ADR-0002](0002-single-postgres-schema-per-service.md).
