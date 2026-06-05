-- Global Health Radar — watchlist-service app schema (V1).
-- Owned by watchlist-service. RLS policies are added separately (V2, Supabase-only).

create schema if not exists app;

create table if not exists app.profile (
    user_id      uuid primary key,
    display_name text,
    created_at   timestamptz not null default now()
);

create table if not exists app.watchlist_item (
    id          bigint generated always as identity primary key,
    user_id     uuid not null,
    target_type text not null,           -- 'disease' | 'country'
    target_ref  text not null,           -- disease slug or ISO3 code
    created_at  timestamptz not null default now(),
    constraint uq_watchlist unique (user_id, target_type, target_ref)
);

create table if not exists app.alert_pref (
    user_id uuid primary key,
    channel text not null default 'in_app',
    enabled boolean not null default true
);

create table if not exists app.notification (
    id                bigint generated always as identity primary key,
    user_id           uuid not null,
    type              text not null,
    title             text not null,
    body              text,
    link              text,
    outbreak_alert_id bigint,
    read              boolean not null default false,
    created_at        timestamptz not null default now(),
    -- Idempotent per (user, outbreak): re-matching never duplicates a notification.
    constraint uq_notification unique (user_id, outbreak_alert_id)
);

create index if not exists ix_watchlist_user on app.watchlist_item (user_id);
create index if not exists ix_notification_user on app.notification (user_id);
