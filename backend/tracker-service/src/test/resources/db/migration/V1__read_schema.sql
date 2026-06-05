-- Test-only schema for tracker-service integration tests.
-- tracker owns NO migrations in production (ingestion-service owns epi/outbreaks);
-- this mirrors the read contract tracker consumes so ITs can stand up a real Postgres.
-- Kept in sync with ingestion-service V1__core_schema.sql (epi + outbreaks portions).

create schema if not exists epi;
create schema if not exists outbreaks;

create table if not exists epi.country (
    id         bigint generated always as identity primary key,
    iso3       text not null unique,
    iso2       text,
    name       text not null,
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
