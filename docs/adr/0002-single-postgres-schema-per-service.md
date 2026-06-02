# ADR-0002: Single Postgres, schema-per-service

- **Status:** Accepted
- **Date:** 2026-06-03

## Context
"Database-per-service" is the enterprise norm, but running multiple managed databases is neither free nor minimalistic. Supabase gives us one managed Postgres (with PostGIS, pgmq) on the free/Pro tier. We need service data isolation without provisioning N databases.

## Decision
Use **one Supabase Postgres** with a **schema per service** and a **least-privilege login role per service**:
- `epi`, `outbreaks` (written by ingestion, read by tracker), `app` (watchlist), `ingestion` (ingestion).
- Each service authenticates as its own role with `search_path` pinned to its schema(s); `usage` on `extensions` for PostGIS.
- **No service uses the `service_role`** (which bypasses RLS).
- Services connect through the **Supavisor session pooler** (port 5432) so HikariCP + prepared statements work and the connection ceiling is multiplexed.
- Each schema owns its **Flyway** migrations, applied by a dedicated migrator role.
- Cross-service access is via API/outbox only — never cross-schema SQL.

## Consequences
- Logical database-per-service isolation (separate schemas + roles) without the cost of separate database instances.
- A future split to physically separate databases is mechanical (schemas are already self-contained).
- Shared read/write on `epi`/`outbreaks` across ingestion (writer) and tracker (reader) is enforced by role grants, not by separate stores — an accepted pragmatic trade.
- Pooler is mandatory: summed HikariCP pools must stay under the plan's pooler ceiling (~200 on Pro/Micro).
