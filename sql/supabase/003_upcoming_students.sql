-- 003_upcoming_students.sql
-- The roster of students expected to enroll. The enrollee form fills in the LRN from this list.
-- Run in the Supabase SQL Editor after 002_database.sql. The sample row is for testing; delete it
-- from the admin side once real students are loaded.

create table enrollment.upcoming_students (
    lrn          text primary key check (lrn ~ '^[0-9]{12}$'),
    full_name    text not null check (length(trim(full_name)) > 0),
    sex          text not null check (sex in ('MALE', 'FEMALE')),
    grade_level  smallint not null check (grade_level in (11, 12)),
    school_year  text not null check (school_year ~ '^[0-9]{4}-[0-9]{4}$'),
    added_at     timestamptz not null default now()
);
comment on table enrollment.upcoming_students is 'Students expected to enroll. The enrollee form fills in the LRN when name and birthdate match.';

alter table enrollment.upcoming_students enable row level security;
alter table enrollment.upcoming_students force row level security;

create policy roster_admin_all on enrollment.upcoming_students for all to app_server
    using (security.app_role() = 'ADMIN') with check (security.app_role() = 'ADMIN');
create policy roster_lookup on enrollment.upcoming_students for select to app_server
    using (security.app_role() in ('ENROLLEE', 'REGISTRAR'));

grant select, insert, update, delete on enrollment.upcoming_students to app_server;

insert into enrollment.upcoming_students (lrn, full_name, sex, grade_level, school_year)
values ('123456789012', 'SAMPLE STUDENT (TEST)', 'MALE', 12, '2027-2028');
