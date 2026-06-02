# ADR-0004: Supabase Auth + OAuth2 resource server

- **Status:** Accepted
- **Date:** 2026-06-03

## Context
The predecessor project hand-rolled authentication: a hardcoded JWT secret (`"secretkey"`), 30-second tokens that were never validated, plaintext passwords stored and returned in responses. We need real, standards-based auth without building (and risking) our own.

## Decision
Delegate authentication to **Supabase Auth** and treat each Spring service as an **OAuth2 Resource Server**:
- The frontend logs in via `@supabase/ssr` / `@supabase/supabase-js`; Supabase issues an **asymmetric RS256 JWT**.
- The token is forwarded as `Authorization: Bearer <jwt>` to the gateway.
- Gateway and watchlist-service validate the JWT **locally against the Supabase JWKS** (`https://<ref>.supabase.co/auth/v1/.well-known/jwks.json`, issuer `…/auth/v1`) — no shared secret, no callback to Auth.
- The `sub` claim identifies the user; watchlist-service scopes all queries by `sub`. RLS on `app.*` is defense-in-depth and powers the per-user Realtime subscription.

## Consequences
- Zero custom auth code, zero stored passwords, zero secret-signing-key risk.
- Stateless, offline JWT validation; zero-downtime key rotation handled by Supabase.
- Spring never holds Supabase's signing secret.
- Dependency on Supabase Auth availability — acceptable, as Postgres/Realtime already make Supabase core.
