# Phase 6 — Frontend (detailed plan)

> **Status:** ✅ complete (branch `phase-6-frontend`, `npm run build` green). Roadmap: [implementation-roadmap.md](2026-06-03-implementation-roadmap.md) · Design §5 (stack), §8 (API), §10 (caching).

**Goal.** A Next.js 16 app (App Router, TS, Tailwind v4, shadcn/ui) for the four features: world map, outbreak feed, trends, and accounts + watchlist + realtime notifications. Public pages read the gateway's public API (RSC fetch); user pages use Supabase auth and the `/api/v1/me/**` API.

## Environment / verification
- Node **v24**, npm **11** present (Homebrew is locked to another user, but Node is already installed).
- **Per-task green = `npm run build`** (Next's production build runs typecheck + ESLint + compile). This is the CI-equivalent gate and needs no running backend (RSC fetches execute only at request time, and are guarded for build/no-backend).
- **Playwright smoke (6.10)**: specs are written but executed in Phase 7 against the deployed stack (a full local run needs gateway + all services + Supabase up, which isn't available in this sandbox). The build gate covers types/lint/compile each task.

## Decisions
- `frontend/` at repo root (per design §14). Scaffold with `create-next-app` (Next 16 / React 19, Tailwind v4, ESLint, `src/`, app router).
- **Data access:** a typed server-side API client hitting `NEXT_PUBLIC_API_BASE` (the gateway). Public GETs via RSC `fetch` with `next: { revalidate }` (ISR). User calls forward the Supabase access token as `Authorization: Bearer`.
- **Auth:** `@supabase/ssr` — cookie session; Next 16 renamed `middleware.ts` → **`proxy.ts`** (refresh session, guard `/watchlist`). Login/logout via Supabase.
- **Map:** MapLibre GL via `react-map-gl/maplibre` (free demo/OSM style; no paid tiles) — choropleth by `/map`. **Charts:** Recharts for `/trends`. **Notifications:** `@supabase/supabase-js` Realtime (Postgres Changes on `app.notification`, RLS-filtered) + a bell.
- Resilient rendering: a typed client that returns empty/fallback when the API base is unset or unreachable, so pages render (and build) without a live backend.

## Tasks (each ends `npm run build` green → conventional commit, no trailers)

- [x] **6.1 Scaffold.** `create-next-app` (TS, Tailwind v4, ESLint, app, `src/`); base layout + nav + "Powered by Supabase/data sources" footer; `.env.example` (`NEXT_PUBLIC_API_BASE`, `NEXT_PUBLIC_SUPABASE_URL`, `NEXT_PUBLIC_SUPABASE_ANON_KEY`); root `.gitignore` ignores `frontend/node_modules`,`.next`. shadcn init.
- [x] **6.2 API client + types.** `lib/api.ts` (typed DTOs mirroring tracker/watchlist; `getDiseases/getCountries/getMap/getTrends/getOutbreaks`; base from env; safe fallbacks) + unit-ish type coverage. ISR revalidate per resource.
- [x] **6.3 Supabase auth.** `@supabase/ssr` browser+server clients; `proxy.ts` session refresh + `/watchlist` guard; login/logout UI; auth context.
- [x] **6.4 World map.** `/` or `/map` — MapLibre choropleth from `/map`, disease + metric selectors, country click → trend link. "Powered by" attribution.
- [x] **6.5 Outbreak feed.** `/outbreaks` — paginated list + filters (disease/region/since) from `/outbreaks`.
- [x] **6.6 Trends.** `/trends` — Recharts time-series; disease/country/metric/date-range controls from `/trends`.
- [x] **6.7 Watchlist UI.** `/watchlist` (guarded) — list/add/remove against `/api/v1/me/watchlist` with the bearer token; alert-prefs toggle.
- [x] **6.8 Notifications.** Client Realtime subscription on `app.notification` + bell dropdown; mark-read via `/api/v1/me/notifications/{id}/read`.
- [x] **6.9 Rendering polish.** ISR/`revalidate` + `Cache-Control`, streaming RSC + `loading.tsx`, SEO metadata + `sitemap`/`robots`.
- [x] **6.10 Smoke tests.** Playwright specs for the core journeys (executed in Phase 7 against the deployed stack).

## Exit criteria
All four features implemented; `npm run build` green; auth + watchlist + realtime wired; "Powered by" + data-source attribution present. Merge `phase-6-frontend` → `main`.

## Watch-outs
Next 16: `middleware.ts` → `proxy.ts`; React 19. Keep secrets out of git (anon key is public-safe but URL/keys via env). MapLibre needs a free style URL (no Mapbox token). RSC fetches must not hard-fail the build when the backend is absent — guard + fallback. `frontend/` is a separate npm project (not in the Maven reactor); CI builds it separately (Phase 7).
