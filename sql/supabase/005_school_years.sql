-- 005_school_years.sql
-- School years, and one enrollment per student per school year.
-- Run in the Supabase SQL Editor after 004_roster_name_match.sql.

create table enrollment.school_years (
    school_year  text primary key check (school_year ~ '^[0-9]{4}-[0-9]{4}$'),
    status       text not null check (status in ('OPEN', 'CLOSED')),
    opened_at    timestamptz,
    closed_at    timestamptz
);
comment on table enrollment.school_years is 'School years. Only one is OPEN for enrollment at a time. Set by the admin.';

alter table enrollment.school_years enable row level security;
alter table enrollment.school_years force row level security;

create policy school_years_admin_all on enrollment.school_years for all to app_server
    using (security.app_role() = 'ADMIN') with check (security.app_role() = 'ADMIN');
create policy school_years_read on enrollment.school_years for select to app_server
    using (security.app_role() in ('ENROLLEE', 'REGISTRAR', 'ADVISER'));

grant select, insert, update, delete on enrollment.school_years to app_server;

insert into enrollment.school_years (school_year, status, opened_at) values ('2026-2027', 'OPEN', now());

-- One enrollment per student per school year, so a Grade 12 form can follow a Grade 11 one.
alter table enrollment.enrollments drop constraint enrollments_lrn_key;
alter table enrollment.enrollments add constraint enrollments_lrn_school_year_key unique (lrn, school_year);
