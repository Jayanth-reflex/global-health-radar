-- Create the pgmq queue for outbreak events, only where pgmq is installed (Supabase).
-- No-op on plain postgres (e.g. test containers), and tolerant of an existing queue.
do $$
begin
    if exists (select 1 from pg_extension where extname = 'pgmq') then
        begin
            perform pgmq.create('outbreak_events');
        exception when others then
            null; -- queue already exists
        end;
    end if;
end $$;
