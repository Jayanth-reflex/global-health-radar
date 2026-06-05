-- TEST-ONLY: stands up the outbreaks.outbreak_alert table that watchlist-service reads (owned by
-- ingestion-service in prod). Mirrors ingestion V1. Lives in test resources so it is applied only
-- against the test container, never in production (where the real table already exists).
create schema if not exists outbreaks;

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
