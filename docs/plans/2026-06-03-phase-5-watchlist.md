# Phase 5 — Auth, watchlist & alerts (detailed plan)

> **Status:** ✅ complete (branch `phase-5-watchlist`, full reactor `verify` green). Roadmap: [implementation-roadmap.md](2026-06-03-implementation-roadmap.md) · Design §7 (data model `app`), §8 (API), §9 (eventing) · ADR-0004 (Supabase Auth resource server), ADR-0005 (outbox + pgmq).

**Goal.** A JWT-scoped `watchlist-service` owning the `app` schema: watchlist CRUD, alert preferences, and notifications — plus the alert pipeline that consumes outbreak events from the pgmq queue, matches them to watchlists, and writes per-user notifications.

## Verified contracts (from Phase 2)
- Queue **`outbreak_events`** (pgmq, Supabase-only; guarded migration no-ops on plain postgres).
- Outbox event: `aggregate_type="outbreak"`, `aggregate_id=<don_id>`, `event_type="outbreak.created"`, payload = WHO-DON alert JSON. The matcher reads the durable `outbreaks.outbreak_alert` row by `don_id` (source of truth), not just the payload.

## Decisions
- **New module `watchlist-service`** (port 8083). Owns `app` schema (Flyway, `default-schema=app`). Reads `outbreaks` (read-only) for matching. Same JWKS resource-server setup as the gateway (defense-in-depth: validates the JWT again, extracts `sub`).
- **Authz = application-layer scoping by JWT `sub`** (ADR-0004 / design §7). Every query filters `user_id = sub`. **RLS** (`user_id = auth.uid()`) is added as a **guarded, Supabase-only migration** (defense-in-depth + to power client Realtime); it no-ops on the plain-postgres test container (`auth.uid()` absent), so ITs exercise the real authz path (app-layer scoping), including an explicit **IDOR** test.
- **Matcher is plain logic, IT-tested** on postgres:16-alpine: given an outbreak + matching watchlist items → idempotent `notification` rows (unique on `user_id, outbreak_alert_id`). The **pgmq consumer** is a thin env-gated scheduled wrapper (`ghr.alerts.consumer.enabled`), only active where pgmq exists (mirrors Phase 2's publisher/relay split).
- **Realtime** per-user push = Supabase Postgres-Changes on `app.notification` filtered by RLS — a **client-side** subscription (Phase 6). Backend's job is correct rows + RLS; no backend Realtime code in v1.
- Test infra: `WatchlistITBase` = singleton postgres (tracker pattern) + JDK `HttpServer` JWKS stub + Nimbus token minting (gateway pattern); `sub` = a UUID; userA/userB tokens for IDOR.

## Tasks (each: failing test → impl → `verify` green → conventional commit, no trailers)

- [x] **5.1 — Module + `app` schema.** `watchlist-service` pom/app/yml; Flyway `V1__app_schema.sql` (`profile`, `watchlist_item` unique(user_id,target_type,target_ref), `alert_pref`, `notification` unique(user_id,outbreak_alert_id)); guarded `V2__app_rls.sql`. **Test:** MigrationIT (tables present). Add module to parent.
- [x] **5.2 — Resource server + `sub`.** SecurityConfig (stateless, csrf off, `/api/v1/me/**` authenticated, actuator open) + JWKS; a `CurrentUser` helper extracting `sub` (UUID). **Test:** folded into 5.3 ITs (401 without token, sub-scoped with token).
- [x] **5.3 — Watchlist CRUD + IDOR.** `GET/POST/DELETE /api/v1/me/watchlist[/{id}]` scoped by `sub`. **Test:** add/list/delete for userA; **IDOR** — userB cannot read or delete userA's item (404, not 403-leak); 401 without token.
- [x] **5.4 — Alert prefs.** `GET/PUT /api/v1/me/alert-prefs` (upsert per user, channel=in_app). **Test:** default on first GET; PUT toggles; scoped by sub.
- [x] **5.5 — Matcher + consumer.** `OutbreakMatcher` (alert.disease_slug/country_codes → watchlist_items → idempotent notifications) + env-gated pgmq `AlertConsumer`. **Test:** seed alert + watchlists → match → notification rows; re-run → no duplicates.
- [x] **5.6 — Notifications API.** `GET /api/v1/me/notifications`, `POST /api/v1/me/notifications/{id}/read` scoped by sub. **Test:** list returns only own; mark-read flips flag; IDOR on mark-read.
- [x] **5.7 — Gateway wiring.** Confirm `/api/v1/me/**` → `watchlist-uri` (added in Phase 4); align default port 8083. **Test:** existing gateway ITs stay green (full reactor verify).

## Exit criteria
End-to-end: ingest outbreak → matcher → notification appears for the watching user; IDOR blocked; JWT enforced; full reactor `verify` green. Merge `phase-5-watchlist` → `main`.

## Watch-outs
RLS + `auth.uid()` only exist on Supabase — keep the RLS migration guarded so the test container (and JDBC owner path) work. Name container ITs `*IT`. `postgres:16-alpine`. Resource server JWT decoder is lazy → placeholder `jwk-set-uri` default keeps the context booting. Store `user_id` as `uuid` (Supabase `sub`); convert with `UUID.fromString`.
