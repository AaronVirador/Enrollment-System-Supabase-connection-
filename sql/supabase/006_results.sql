-- 006_results.sql
-- Grade 11 results marked by the adviser, turned on per school year by the admin.
-- Run in the Supabase SQL Editor after 005_school_years.sql.

alter table enrollment.school_years add column if not exists results_open boolean not null default false;

create table enrollment.results (
    lrn          text not null,
    school_year  text not null references enrollment.school_years (school_year),
    result       text not null check (result in ('PASSED', 'DID_NOT_PASS')),
    marked_by    text not null,
    marked_at    timestamptz not null default now(),
    primary key (lrn, school_year)
);
comment on table enrollment.results is 'Grade 11 result per student per school year. Written by the adviser while results marking is on.';

alter table enrollment.results enable row level security;
alter table enrollment.results force row level security;

create policy results_read on enrollment.results for select to app_server
    using (security.app_role() in ('ADVISER', 'ADMIN', 'REGISTRAR'));
create policy results_adviser_insert on enrollment.results for insert to app_server
    with check (security.app_role() = 'ADVISER' and marked_by = (security.app_user_id())::text);
create policy results_adviser_update on enrollment.results for update to app_server
    using (security.app_role() = 'ADVISER')
    with check (security.app_role() = 'ADVISER' and marked_by = (security.app_user_id())::text);

grant select, insert, update on enrollment.results to app_server;

-- Every change is kept, with who made it and when.
create table audit.result_history (
    id           bigserial primary key,
    lrn          text not null,
    school_year  text not null,
    old_result   text,
    new_result   text not null,
    changed_by   text not null,
    changed_at   timestamptz not null default now()
);

create or replace function audit.log_result_change() returns trigger
language plpgsql security definer set search_path = '' as $$
begin
    insert into audit.result_history (lrn, school_year, old_result, new_result, changed_by)
    values (new.lrn, new.school_year,
            case when tg_op = 'UPDATE' then old.result end,
            new.result, new.marked_by);
    return new;
end $$;

revoke execute on function audit.log_result_change() from public;

create trigger results_audit after insert or update on enrollment.results
    for each row execute function audit.log_result_change();
