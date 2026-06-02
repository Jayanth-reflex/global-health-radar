# ADR-0010: Data sources

- **Status:** Accepted
- **Date:** 2026-06-03

## Context
The tracker must cover multiple diseases globally from sources that are free, API-accessible, reasonably fresh, and — critically — **license-permissive for a public app**. Many well-known feeds fail one of these tests.

## Decision
Use a **three-source spine** for v1:
- **Our World in Data** — multi-disease global counts (mpox, cholera, measles, polio, influenza, COVID), clean grapher CSV/JSON, **CC BY 4.0**, daily.
- **WHO Disease Outbreak News** — authoritative global outbreak alerts, OData/JSON, CC BY-NC-SA 3.0 IGO (non-commercial), hourly poll.
- **WHO FluNet/FluID** — global influenza/RSV/COVID weekly counts, CSV.

## Consequences
- Genuinely global + multi-disease + redistributable for a (non-commercial) public app.
- Mixed access shapes (clean JSON, OData, CSV) — the ingestion layer must handle all three; WHO content carries a non-commercial license (honor attribution + non-commercial use).

### Explicitly excluded (and why)
- **JHU CSSE** — COVID feed frozen since 2023-03-10 (stale).
- **GISAID / outbreak.info genomics** — redistribution/redisplay **prohibited** by terms.
- **ProMED** — programmatic access is paid (samdesk API); free tier is read/scrape with restrictive copyright.
- **HealthMap** — no supported public API.
- **ECDC / PAHO / Africa CDC** — CSV/PDF/portal only, no REST API (candidates for post-v1 scheduled CSV ingestion).
- **CDC Socrata, GDELT, Nextstrain** — strong but post-v1 (US-only depth / news signal / genomics).
