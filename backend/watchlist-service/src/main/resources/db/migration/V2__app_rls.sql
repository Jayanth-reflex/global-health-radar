-- Row-level security for the app schema. Per design §7 / ADR-0004, the backend authorizes by
-- scoping every query to the JWT `sub` at the application layer; RLS is defense-in-depth and powers
-- the client-side Supabase Realtime subscription (Postgres Changes filtered by auth.uid()).
--
-- auth.uid() exists only on Supabase, so this migration is guarded: it is a no-op on the plain
-- postgres test container (and the backend's JDBC owner role bypasses RLS regardless).
do $$
begin
    if exists (select 1 from pg_proc p join pg_namespace n on n.oid = p.pronamespace
               where n.nspname = 'auth' and p.proname = 'uid') then
        execute 'alter table app.profile enable row level security';
        execute 'alter table app.watchlist_item enable row level security';
        execute 'alter table app.alert_pref enable row level security';
        execute 'alter table app.notification enable row level security';
        execute 'create policy p_profile on app.profile using (user_id = auth.uid())';
        execute 'create policy p_watchlist on app.watchlist_item using (user_id = auth.uid())';
        execute 'create policy p_alert_pref on app.alert_pref using (user_id = auth.uid())';
        execute 'create policy p_notification on app.notification using (user_id = auth.uid())';
    end if;
end $$;
