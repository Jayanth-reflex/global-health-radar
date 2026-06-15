-- =============================================================================
-- Global Health Radar — Supabase PRODUCTION bootstrap (idempotent)
-- =============================================================================
-- WHAT THIS DOES
--   Prepares a fresh Supabase Postgres for the GHR backend services BEFORE they
--   boot and run their Flyway migrations. It installs the required extensions,
--   creates the durable pgmq queue, creates the least-privilege LOGIN roles each
--   service connects as, sets schema ownership so each service's Flyway can build
--   its own tables, grants least-privilege cross-schema access, and registers the
--   notification table with Supabase Realtime.
--
-- WHO RUNS IT
--   Run as the `postgres` superuser in the Supabase SQL editor (or via psql with
--   the project's superuser connection). It needs superuser to CREATE EXTENSION,
--   CREATE ROLE, and ALTER PUBLICATION supabase_realtime.
--
-- RUN ORDER (run this file TWICE — once before services, once after first boot)
--   1. Run THIS FILE FIRST (as postgres). Extensions, queue, roles, schema
--      ownership, and default-privilege grants are established now.
--   2. Set each role's password out-of-band (see the ALTER ROLE placeholders
--      below) — this file stores NO secrets.
--   3. Start the services. Each service runs its Flyway migrations on first boot,
--      creating its tables (ingestion -> epi/outbreaks/ingestion; watchlist -> app).
--   4. RE-RUN THIS FILE ONCE more (as postgres). The schema- and table-dependent
--      grants and the `app.notification` Realtime publication only take effect
--      once those objects exist; the second run applies them. This file is fully
--      idempotent, so re-running is safe.
--
-- SECRETS
--   None are stored here. Passwords are set by the operator out-of-band via the
--   commented `ALTER ROLE ... WITH PASSWORD` placeholders (or Supabase secrets).
--
-- IDEMPOTENCY
--   Every statement is guarded (IF NOT EXISTS / DO-block existence checks /
--   ALTER ... wrapped) so the whole file is safe to run any number of times.
-- =============================================================================


-- -----------------------------------------------------------------------------
-- 1. Extensions
-- -----------------------------------------------------------------------------
-- PostGIS powers the geospatial map queries. On Supabase it lives in the
-- dedicated `extensions` schema (matching supabase/migrations/0001).
create extension if not exists postgis with schema extensions;

-- pgmq is the durable outbox -> queue transport (ingestion publishes, watchlist
-- consumes). `cascade` pulls in its dependencies. If pgmq is unavailable on this
-- Supabase plan/instance, do NOT hard-fail the whole bootstrap — warn and move on
-- (the services degrade gracefully: the queue features are feature-flagged off).
do $$
begin
    create extension if not exists pgmq cascade;
    raise notice 'pgmq extension is present.';
exception
    when others then
        raise notice 'pgmq extension could not be installed (%). Skipping queue + pgmq grants. Enable pgmq in the Supabase dashboard, then re-run this file.', sqlerrm;
end $$;


-- -----------------------------------------------------------------------------
-- 2. pgmq queue used by ingestion/watchlist
-- -----------------------------------------------------------------------------
-- Queue name MUST match the services:
--   ingestion: OutboxRelay/PgmqPublisher -> pgmq.send('outbreak_events', ...)
--              and Flyway V3 -> pgmq.create('outbreak_events')
--   watchlist: AlertConsumer -> pgmq.read('outbreak_events', ...) / pgmq.delete(...)
-- Guarded so a re-run (queue already exists) does not error, and so it is a no-op
-- when pgmq is not installed.
do $$
begin
    if exists (select 1 from pg_extension where extname = 'pgmq') then
        if not exists (select 1 from pgmq.list_queues() where queue_name = 'outbreak_events') then
            perform pgmq.create('outbreak_events');
            raise notice 'Created pgmq queue "outbreak_events".';
        else
            raise notice 'pgmq queue "outbreak_events" already exists; nothing to do.';
        end if;
    else
        raise notice 'pgmq not installed; skipping queue creation.';
    end if;
exception
    -- Older pgmq builds may lack list_queues(); fall back to a tolerant create.
    when undefined_function then
        begin
            perform pgmq.create('outbreak_events');
            raise notice 'Created pgmq queue "outbreak_events" (fallback path).';
        exception when others then
            raise notice 'pgmq queue "outbreak_events" already exists or could not be created (%).', sqlerrm;
        end;
end $$;


-- -----------------------------------------------------------------------------
-- 3. Least-privilege LOGIN roles
-- -----------------------------------------------------------------------------
-- Exact role names are taken from docs/runbook.md §3 and infra/.env.example.
-- These are application LOGIN roles — services connect as these, NEVER as
-- `service_role` or `postgres`.
--   ghr_ingest  — ingestion-service
--   ghr_tracker — tracker-service (read-only)
--   ghr_app     — watchlist-service (owns app.*, operates under RLS)
--
-- NO passwords are set here. After running this file, the operator MUST set each
-- password out-of-band by uncommenting + filling the ALTER ROLE lines below
-- (or via the Supabase dashboard / secrets manager).

do $$
begin
    if not exists (select from pg_roles where rolname = 'ghr_ingest') then
        create role ghr_ingest login;
        raise notice 'Created role ghr_ingest.';
    end if;
end $$;

do $$
begin
    if not exists (select from pg_roles where rolname = 'ghr_tracker') then
        create role ghr_tracker login;
        raise notice 'Created role ghr_tracker.';
    end if;
end $$;

do $$
begin
    if not exists (select from pg_roles where rolname = 'ghr_app') then
        create role ghr_app login;
        raise notice 'Created role ghr_app.';
    end if;
end $$;

-- >>> OPERATOR: set these out-of-band. DO NOT commit real passwords. <<<
-- ALTER ROLE ghr_ingest  WITH PASSWORD '<<SET_ghr_ingest_PASSWORD>>';
-- ALTER ROLE ghr_tracker WITH PASSWORD '<<SET_ghr_tracker_PASSWORD>>';
-- ALTER ROLE ghr_app     WITH PASSWORD '<<SET_ghr_app_PASSWORD>>';

-- The services connect to the `postgres` database (see each application.yml JDBC
-- URL: jdbc:postgresql://<host>:5432/postgres). Allow the roles to connect to it.
-- (On Supabase, PUBLIC already has CONNECT on `postgres`; this is belt-and-braces.)
grant connect on database postgres to ghr_ingest, ghr_tracker, ghr_app;

-- Supabase's `postgres` is a privileged role, NOT a true superuser. To run
-- `CREATE SCHEMA ... AUTHORIZATION <role>` and assign object ownership to the app
-- roles below, `postgres` must be a MEMBER of those roles with the SET option.
-- In PG16 the membership a CREATEROLE role auto-receives does NOT include SET, so
-- `SET ROLE`/owner-assignment fails with "must be able to SET ROLE ...". Grant it
-- explicitly (idempotent; WITH SET TRUE is the PG16 default for role membership).
grant ghr_ingest, ghr_tracker, ghr_app to postgres;

-- ghr_ingest/ghr_app create their schemas via Flyway (`create schema if not exists`).
-- Postgres checks CREATE-on-database BEFORE the IF-NOT-EXISTS short-circuit, so these
-- roles need CREATE on the database even though §4 pre-creates the schemas. tracker is
-- read-only (no schema creation) so it is intentionally excluded.
grant create on database postgres to ghr_ingest, ghr_app;


-- -----------------------------------------------------------------------------
-- 4. Schema ownership
-- -----------------------------------------------------------------------------
-- The service schemas are normally created by supabase/migrations/0001 and by
-- each service's own Flyway "create schema if not exists". We (as postgres)
-- create them here too and assign OWNERSHIP to the owning service role, so that:
--   * each owner's Flyway `create table` succeeds with no extra CREATE grants, and
--   * tables the owner creates later are fully owned by it (works under RLS), and
--   * the `ALTER DEFAULT PRIVILEGES FOR ROLE <owner>` grants below reliably apply
--     to those future tables.
-- Ownership model (verified against the Flyway migrations):
--   epi, outbreaks, ingestion  -> owned by ghr_ingest  (ingestion-service)
--   app                        -> owned by ghr_app     (watchlist-service)
-- `create schema if not exists ... authorization <role>` is idempotent; we then
-- re-assert ownership in case the schema pre-existed with a different owner.
create schema if not exists epi        authorization ghr_ingest;
create schema if not exists outbreaks  authorization ghr_ingest;
create schema if not exists ingestion  authorization ghr_ingest;
create schema if not exists app        authorization ghr_app;

alter schema epi       owner to ghr_ingest;
alter schema outbreaks owner to ghr_ingest;
alter schema ingestion owner to ghr_ingest;
alter schema app       owner to ghr_app;

comment on schema epi       is 'Normalized disease metrics and country geography';
comment on schema outbreaks is 'WHO Disease Outbreak News alerts';
comment on schema ingestion is 'Ingestion job state, source cursors, transactional outbox';
comment on schema app       is 'User watchlist, alert preferences, notifications';


-- -----------------------------------------------------------------------------
-- 5. Least-privilege grants
-- -----------------------------------------------------------------------------
-- NOTE ON ORDERING: Table-level grants below only affect tables that ALREADY
-- exist. Because the tables are created later by Flyway on first service boot,
-- the per-table GRANTs are no-ops on the FIRST run of this file and only take
-- effect on the RE-RUN after first boot. The ALTER DEFAULT PRIVILEGES statements,
-- however, take effect on the FIRST run and auto-grant on every table the owner
-- creates afterward — so a single first run is sufficient for the common path,
-- and the re-run simply backfills any objects/edge cases. Each schema's grants
-- are wrapped in an existence check so this file is safe even before the schemas
-- exist (they will, since §4 creates them).

-- === ingestion-service (ghr_ingest): read/write epi, outbreaks, ingestion ====
-- ghr_ingest OWNS these schemas (see §4), so it inherently has full DDL/DML on
-- its own current and future objects. These grants are explicit/defensive and
-- harmless to re-run.
do $$
begin
    if exists (select from information_schema.schemata where schema_name = 'epi') then
        grant usage, create on schema epi to ghr_ingest;
        grant select, insert, update, delete on all tables    in schema epi to ghr_ingest;
        grant usage, select                  on all sequences in schema epi to ghr_ingest;
        alter default privileges for role ghr_ingest in schema epi
            grant select, insert, update, delete on tables to ghr_ingest;
        alter default privileges for role ghr_ingest in schema epi
            grant usage, select on sequences to ghr_ingest;
    else
        raise notice 'Schema "epi" does not exist yet; re-run this file after ingestion-service first boot.';
    end if;

    if exists (select from information_schema.schemata where schema_name = 'outbreaks') then
        grant usage, create on schema outbreaks to ghr_ingest;
        grant select, insert, update, delete on all tables    in schema outbreaks to ghr_ingest;
        grant usage, select                  on all sequences in schema outbreaks to ghr_ingest;
        alter default privileges for role ghr_ingest in schema outbreaks
            grant select, insert, update, delete on tables to ghr_ingest;
        alter default privileges for role ghr_ingest in schema outbreaks
            grant usage, select on sequences to ghr_ingest;
    else
        raise notice 'Schema "outbreaks" does not exist yet; re-run this file after ingestion-service first boot.';
    end if;

    if exists (select from information_schema.schemata where schema_name = 'ingestion') then
        grant usage, create on schema ingestion to ghr_ingest;
        grant select, insert, update, delete on all tables    in schema ingestion to ghr_ingest;
        grant usage, select                  on all sequences in schema ingestion to ghr_ingest;
        alter default privileges for role ghr_ingest in schema ingestion
            grant select, insert, update, delete on tables to ghr_ingest;
        alter default privileges for role ghr_ingest in schema ingestion
            grant usage, select on sequences to ghr_ingest;
    else
        raise notice 'Schema "ingestion" does not exist yet; re-run this file after ingestion-service first boot.';
    end if;
end $$;

-- === tracker-service (ghr_tracker): READ-ONLY on epi, outbreaks =============
-- USAGE + SELECT on existing tables, plus ALTER DEFAULT PRIVILEGES FOR ROLE
-- ghr_ingest (the schema owner) so future tables created by ingestion are
-- automatically SELECT-able by tracker. No INSERT/UPDATE/DELETE, no CREATE.
do $$
begin
    if exists (select from information_schema.schemata where schema_name = 'epi') then
        grant usage on schema epi to ghr_tracker;
        grant select on all tables in schema epi to ghr_tracker;
        alter default privileges for role ghr_ingest in schema epi
            grant select on tables to ghr_tracker;
    else
        raise notice 'Schema "epi" does not exist yet; re-run this file after ingestion-service first boot to grant tracker read access.';
    end if;

    if exists (select from information_schema.schemata where schema_name = 'outbreaks') then
        grant usage on schema outbreaks to ghr_tracker;
        grant select on all tables in schema outbreaks to ghr_tracker;
        alter default privileges for role ghr_ingest in schema outbreaks
            grant select on tables to ghr_tracker;
    else
        raise notice 'Schema "outbreaks" does not exist yet; re-run this file after ingestion-service first boot to grant tracker read access.';
    end if;
end $$;

-- === watchlist-service (ghr_app): read/write app; read outbreaks ============
-- ghr_app OWNS the app schema (see §4) so it has full rights on its own tables
-- and can operate under RLS. It also needs read-only access to outbreaks (the
-- OutbreakMatcher reads outbreak alerts to build notifications).
do $$
begin
    if exists (select from information_schema.schemata where schema_name = 'app') then
        grant usage, create on schema app to ghr_app;
        grant select, insert, update, delete on all tables    in schema app to ghr_app;
        grant usage, select                  on all sequences in schema app to ghr_app;
        alter default privileges for role ghr_app in schema app
            grant select, insert, update, delete on tables to ghr_app;
        alter default privileges for role ghr_app in schema app
            grant usage, select on sequences to ghr_app;
    else
        raise notice 'Schema "app" does not exist yet; re-run this file after watchlist-service first boot.';
    end if;

    if exists (select from information_schema.schemata where schema_name = 'outbreaks') then
        grant usage on schema outbreaks to ghr_app;
        grant select on all tables in schema outbreaks to ghr_app;
        -- Future outbreaks tables are created by ingestion (ghr_ingest), so the
        -- default privilege must be declared FOR ROLE ghr_ingest.
        alter default privileges for role ghr_ingest in schema outbreaks
            grant select on tables to ghr_app;
    else
        raise notice 'Schema "outbreaks" does not exist yet; re-run this file after ingestion-service first boot to grant watchlist read access.';
    end if;
end $$;

-- === pgmq access ============================================================
-- ingestion publishes (pgmq.send/create) -> needs EXECUTE on pgmq functions and
-- write on the queue's backing table. watchlist consumes (pgmq.read/delete) ->
-- needs EXECUTE + read/write on the queue table (read() updates vt; delete()
-- removes rows). Granting USAGE on the schema + EXECUTE on all functions +
-- DML on the queue table covers both. Guarded so it is a no-op without pgmq.
do $$
begin
    if exists (select from information_schema.schemata where schema_name = 'pgmq') then
        grant usage on schema pgmq to ghr_ingest, ghr_app;
        grant execute on all functions in schema pgmq to ghr_ingest, ghr_app;
        alter default privileges in schema pgmq
            grant execute on functions to ghr_ingest, ghr_app;

        -- The queue's backing table (pgmq.q_outbreak_events) is created by
        -- pgmq.create(); read()/send()/delete() touch it directly. Grant DML on
        -- existing pgmq tables and default-privilege future ones.
        grant select, insert, update, delete on all tables in schema pgmq to ghr_ingest, ghr_app;
        alter default privileges in schema pgmq
            grant select, insert, update, delete on tables to ghr_ingest, ghr_app;
        grant usage, select on all sequences in schema pgmq to ghr_ingest, ghr_app;
        alter default privileges in schema pgmq
            grant usage, select on sequences to ghr_ingest, ghr_app;

        raise notice 'Granted pgmq access to ghr_ingest and ghr_app.';
    else
        raise notice 'pgmq schema not present; skipping pgmq grants. Re-run after enabling pgmq.';
    end if;
end $$;


-- === Supabase auth schema (for RLS policies referencing auth.uid()) ==========
-- watchlist V2__app_rls.sql creates policies `using (user_id = auth.uid())`. To
-- CREATE those policies ghr_app must resolve auth.uid() → it needs USAGE on the
-- Supabase `auth` schema. (Runtime EXECUTE on auth.uid() is already granted by
-- Supabase to authenticated/anon.) Guarded: the auth schema exists only on Supabase.
do $$
begin
    if exists (select 1 from information_schema.schemata where schema_name = 'auth') then
        -- postgres cannot GRANT auth-schema USAGE directly (auth is owned by
        -- supabase_auth_admin), so ghr_app inherits it via membership in Supabase's
        -- `authenticated` role — enough to reference auth.uid() when creating policies.
        grant authenticated to ghr_app;
        raise notice 'Granted authenticated (auth.uid access) to ghr_app.';
    else
        raise notice 'No auth schema (not Supabase); skipping auth grant.';
    end if;
end $$;


-- -----------------------------------------------------------------------------
-- 6. Supabase Realtime publication
-- -----------------------------------------------------------------------------
-- The client notification bell subscribes to Postgres Changes on app.notification
-- (RLS-filtered by auth.uid()). Add the table to the supabase_realtime publication.
-- Guarded twice: only if the table exists (created by watchlist Flyway V1), and
-- only if it is not already a member (so a re-run does not error).
do $$
begin
    if not exists (select 1 from pg_publication where pubname = 'supabase_realtime') then
        raise notice 'Publication "supabase_realtime" not found; skipping. (Expected to exist on Supabase.)';
    elsif not exists (
        select 1
        from information_schema.tables
        where table_schema = 'app' and table_name = 'notification'
    ) then
        raise notice 'Table app.notification does not exist yet; re-run this file after watchlist-service first migration to add it to supabase_realtime.';
    elsif exists (
        select 1
        from pg_publication_tables
        where pubname = 'supabase_realtime'
          and schemaname = 'app'
          and tablename  = 'notification'
    ) then
        raise notice 'app.notification already in supabase_realtime publication; nothing to do.';
    else
        execute 'alter publication supabase_realtime add table app.notification';
        raise notice 'Added app.notification to supabase_realtime publication.';
    end if;
end $$;


-- =============================================================================
-- End of bootstrap. Reminder: set the three role passwords out-of-band, then
-- re-run this file once after the services' first boot so the schema-dependent
-- grants and the Realtime publication apply to the now-existing objects.
-- =============================================================================
