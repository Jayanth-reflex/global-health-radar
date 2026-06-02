# ADR-0005: Outbox + Postgres queue for eventing

- **Status:** Accepted
- **Date:** 2026-06-03

## Context
The alert pipeline is event-driven: a newly ingested WHO outbreak must reliably trigger watchlist matching and per-user notifications. A true message broker (Kafka/RabbitMQ) is the textbook choice but adds an external dependency, an account, and ops overhead, working against "free + minimalistic." We must not lose events if a consumer is down.

## Decision
Use the **Transactional Outbox** pattern over a **Postgres-backed queue**:
- ingestion-service writes the `outbreak_alert` **and** an `ingestion.outbox` row in the **same transaction**.
- A relay moves unprocessed outbox rows into a **pgmq** queue (or `LISTEN`/`NOTIFY` for v1 simplicity) and marks them processed.
- watchlist-service consumes the queue, matches against `watchlist_item`, and inserts `notification` rows.
- Public live updates use **Supabase Realtime Broadcast**; per-user notifications use **Realtime Postgres Changes + RLS**.

## Consequences
- Atomic, durable event production — no lost alerts even across crashes (at-least-once delivery; consumers are idempotent).
- No broker to host, secure, or pay for; everything lives in the database we already run.
- Lower throughput ceiling than a real broker — irrelevant at this volume (outbreaks are sparse).
- If event volume/fan-out grows, the producer/consumer seam allows swapping pgmq for Kafka/RabbitMQ without touching business logic.
