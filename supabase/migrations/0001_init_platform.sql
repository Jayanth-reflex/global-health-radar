-- Global Health Radar — platform migration 0001
-- Extensions and per-service schemas. Tables/roles/RLS are added by later,
-- service-owned migrations (see design spec §7).

-- Extensions (installed into the dedicated "extensions" schema)
create extension if not exists postgis with schema extensions;   -- geospatial map queries
create extension if not exists pgmq;                              -- outbox -> queue (Phase 2/5)

-- Service schemas (one per service; database-per-service, logical)
create schema if not exists epi;          -- disease metrics + geography (ingestion writes, tracker reads)
create schema if not exists outbreaks;    -- WHO Disease Outbreak News alerts
create schema if not exists app;          -- user watchlist / prefs / notifications
create schema if not exists ingestion;    -- job state + outbox

comment on schema epi is 'Normalized disease metrics and country geography';
comment on schema outbreaks is 'WHO Disease Outbreak News alerts';
comment on schema app is 'User watchlist, alert preferences, notifications';
comment on schema ingestion is 'Ingestion job state, source cursors, transactional outbox';
