-- Global Health Radar — ingestion-service core schema (V1)
-- Self-contained: prerequisites are idempotent on Supabase (already present) and
-- required on a bare PostGIS test container. The PostGIS geometry type is schema-
-- qualified (extensions.geometry) so DDL does not depend on search_path.

create schema if not exists epi;
create schema if not exists outbreaks;
create schema if not exists ingestion;

-- ── epi (disease metrics + geography) ──────────────────────────────────────
-- NOTE: PostGIS geom/centroid columns are added in a later migration alongside
-- geometry loading, so tests run on a plain arm64-native postgres image.
create table if not exists epi.country (
    id         bigint generated always as identity primary key,
    iso3       char(3) not null unique,
    iso2       char(2),
    name       text   not null,
    region     text,
    who_region text,
    population bigint
);

create table if not exists epi.disease (
    id          bigint generated always as identity primary key,
    slug        text not null unique,
    name        text not null,
    category    text,
    description text
);

create table if not exists epi.metric (
    id          bigint generated always as identity primary key,
    disease_id  bigint not null references epi.disease(id),
    country_id  bigint references epi.country(id),
    metric_date date   not null,
    metric_type text   not null,
    value       double precision,
    per_capita  double precision,
    source      text   not null,
    ingested_at timestamptz not null default now(),
    constraint uq_metric unique nulls not distinct
        (disease_id, country_id, metric_date, metric_type, source)
);

create or replace view epi.metric_latest as
select distinct on (disease_id, country_id, metric_type)
       disease_id, country_id, metric_type, metric_date, value, per_capita, source
from epi.metric
order by disease_id, country_id, metric_type, metric_date desc;

-- ── outbreaks (WHO Disease Outbreak News) ──────────────────────────────────
create table if not exists outbreaks.outbreak_alert (
    id            bigint generated always as identity primary key,
    don_id        text not null unique,
    title         text not null,
    summary       text,
    disease_slug  text,
    country_codes text[],
    who_region    text,
    url           text,
    published_at  timestamptz,
    ingested_at   timestamptz not null default now()
);

-- ── ingestion (job state + transactional outbox) ───────────────────────────
create table if not exists ingestion.source (
    id            bigint generated always as identity primary key,
    name          text not null unique,
    enabled       boolean not null default true,
    schedule_cron text,
    last_run_at   timestamptz,
    last_status   text,
    cursor        jsonb
);

create table if not exists ingestion.job_run (
    id            bigint generated always as identity primary key,
    source_name   text not null,
    started_at    timestamptz not null default now(),
    finished_at   timestamptz,
    status        text not null,
    rows_upserted integer,
    error         text
);

create table if not exists ingestion.outbox (
    id             bigint generated always as identity primary key,
    aggregate_type text not null,
    aggregate_id   text not null,
    event_type     text not null,
    payload        jsonb not null,
    created_at     timestamptz not null default now(),
    processed_at   timestamptz
);
