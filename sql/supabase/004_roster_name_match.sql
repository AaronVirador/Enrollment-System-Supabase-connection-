-- 004_roster_name_match.sql
-- The enrollee form matches a roster student by last name, first name and birthdate.
-- Run in the Supabase SQL Editor after 003_upcoming_students.sql.

alter table enrollment.upcoming_students
    add column last_name  text,
    add column first_name text,
    add column birthdate  date;

update enrollment.upcoming_students
   set last_name = 'SAMPLE', first_name = 'STUDENT', birthdate = '2009-06-15'
 where lrn = '123456789012';

alter table enrollment.upcoming_students
    alter column last_name  set not null,
    alter column first_name set not null,
    alter column birthdate  set not null;

create index upcoming_students_name_idx on enrollment.upcoming_students (upper(last_name), upper(first_name), birthdate);
