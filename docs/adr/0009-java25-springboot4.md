# ADR-0009: Java 25 + Spring Boot 4 + Spring Cloud 2025.1

- **Status:** Accepted
- **Date:** 2026-06-03

## Context
Greenfield backend in mid-2026. The brief said "Java 24 or latest." Java 24 is non-LTS (March 2025, ~6-month patch window, already superseded). We want current, supportable versions with first-class framework support and modern concurrency.

## Decision
- **Java 25 (LTS)** — current LTS (GA 2025-09-16); long support, finalized Scoped Values, no virtual-thread `synchronized` pinning, first-class Spring Boot 4 support. (Not 24/26, which are non-LTS.)
- **Spring Boot 4.0.x** (GA 2025-11-20, on Spring Framework 7) — supports Java 17–26, first-class 25.
- **Spring Cloud 2025.1 "Oakwood"** — the release train paired with Boot 4.0.
- **Spring Cloud Gateway Server MVC** (servlet) + **virtual threads** (`spring.threads.virtual.enabled=true`) — blocking-style code with high I/O scalability, no reactive cognitive tax.
- **Inter-service:** `@HttpExchange` HTTP Interface clients over RestClient (OpenFeign is in maintenance mode).
- **Build:** Maven multi-module.

## Consequences
- On a supported LTS with active patches and the newest framework line; long shelf life.
- Virtual threads suit this I/O-bound workload (DB + external feeds).
- Local dev needs JDK 25 installed (currently 21 + 24 present) — a one-time toolchain step.
- Spring Boot 4 / Oakwood breaking changes (Jakarta EE 11, Jackson 3, renamed gateway artifacts) are accepted as the cost of being current.
