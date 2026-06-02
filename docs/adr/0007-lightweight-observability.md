# ADR-0007: Lightweight observability

- **Status:** Accepted
- **Date:** 2026-06-03

## Context
Observability is the strongest enterprise signal, but a full distributed-tracing backend (OpenTelemetry → Grafana Cloud/Tempo) adds setup and an external account. For a single-instance system with sparse traffic, the marginal value of distributed tracing in v1 is low.

## Decision
Ship **lightweight observability** in v1:
- **Health/readiness** via Spring Boot Actuator (liveness + readiness groups).
- **Metrics** via Micrometer (Prometheus-format endpoint).
- **Structured JSON logging** (Logback) with a **correlation id** injected at the gateway and propagated via MDC across services and the outbox/queue.
- Use **Micrometer Observation** APIs so OpenTelemetry tracing export can be enabled later without code changes.

## Consequences
- Real operational visibility (health, metrics, correlated logs) with no external tracing backend to run.
- Cross-service request correlation works today via the correlation id, even without full traces.
- Distributed tracing is a configuration/dependency addition later (Observation instrumentation already in place).
- Trade-off: no flame-graph spans in v1 — acceptable at this scale.
