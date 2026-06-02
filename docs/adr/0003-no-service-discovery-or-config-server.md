# ADR-0003: No service discovery or config server

- **Status:** Accepted
- **Date:** 2026-06-03

## Context
The classic Spring Cloud Netflix stack (Eureka discovery + Spring Cloud Config Server) is often equated with "enterprise microservices." This project explicitly targets enterprise *patterns* but excludes horizontal scaling and multi-instance topologies, and must stay free and minimalistic.

## Decision
**Skip Eureka and Spring Cloud Config Server.**
- **Discovery:** the gateway uses **static routes** to known hostnames (Docker Compose service names / Cloud Run URLs). With one instance per service there is nothing dynamic to discover.
- **Config:** **12-factor environment variables** (and `.env` per service locally, host secret store in prod). No central config service to run, secure, and keep available.

## Consequences
- Two fewer always-on services to host (meaningful on a free RAM budget) and less operational surface.
- Modern-enterprise-aligned: on Kubernetes these concerns are platform-native (DNS, ConfigMaps/Secrets); Eureka/Config Server are increasingly legacy.
- If the system later needs dynamic scaling or many services, discovery (k8s DNS / Consul) and centralized config (Config Server / Vault) can be introduced — boundaries already assume network calls by hostname + env config, so the change is additive.
- Trade-off: no dynamic config refresh or git-backed config history in v1 (acceptable for this scope).
