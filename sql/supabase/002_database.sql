-- 002_database.sql
-- The full database for the enrollment system. It replaces 001_auth.sql.
--
-- Layout (one schema per job, so every table is easy to find):
--   accounts    staff logins and password reset requests
--   security    sessions and login lockouts (server use only)
--   enrollment  sections, enrollment forms and requirement checks
--   documents   adviser document cards (links and uploaded files)
--   audit       history and login logs (add-only, nobody can edit them)
--
-- Rules applied here:
--   * Row Level Security is ON and FORCED on every table.
--   * None of these schemas is exposed to the browser API (anon / authenticated get nothing).
--   * The Java server connects as the role app_server, never as the admin or service key.
--   * Every request sets app.role and app.user_id at the start of its transaction, and the
--     policies below check those values. Roles:
--       ADMIN      full access
--       REGISTRAR  reads enrollments, sections and approved document cards; decides requirements
--       ADVISER    reads and edits only the approved students in sections assigned to them
--       ENROLLEE   the public form: can only insert a new PENDING enrollment, can read nothing
--       SYSTEM     the server handling login, logout and password reset (no browsing of data)

-- 1. Undo 001_auth.sql --------------------------------------------------------
drop table if exists public.sessions, public.login_throttle,
                     public.password_reset_requests, public.users cascade;

-- 2. Schemas ------------------------------------------------------------------
create schema if not exists accounts;
create schema if not exists security;
create schema if not exists enrollment;
create schema if not exists documents;
create schema if not exists audit;

comment on schema accounts   is 'Staff logins and password reset requests.';
comment on schema security   is 'Sessions and login lockouts. Used by the server only.';
comment on schema enrollment is 'Sections, enrollment forms and requirement checks.';
comment on schema documents  is 'Adviser document cards: links and uploaded files.';
comment on schema audit      is 'History and login logs. Add-only.';

-- Keep these schemas away from the browser API.
revoke all on schema accounts, security, enrollment, documents, audit from public, anon, authenticated;

-- 3. Helper functions used by the policies -----------------------------------
create or replace function security.app_role() returns text
language sql stable set search_path = '' as $$
    select coalesce(nullif(current_setting('app.role', true), ''), 'NONE')
$$;

create or replace function security.app_user_id() returns uuid
language sql stable set search_path = '' as $$
    select nullif(current_setting('app.user_id', true), '')::uuid
$$;

comment on function security.app_role()    is 'The role of the person making this request, set by the server.';
comment on function security.app_user_id() is 'The account id of the person making this request, set by the server.';

-- 4. Accounts -----------------------------------------------------------------
create table accounts.users (
    id                   uuid primary key default gen_random_uuid(),
    username             text not null unique check (username ~ '^[a-z0-9._-]{3,40}$'),
    full_name            text not null check (length(trim(full_name)) > 0),
    role                 text not null check (role in ('ADMIN', 'ADVISER', 'REGISTRAR')),
    password_hash        text not null,  -- pbkdf2_sha256$<iterations>$<salt>$<hash>, never plain text
    must_change_password boolean not null default false,
    is_active            boolean not null default true,
    created_at           timestamptz not null default now(),
    last_login_at        timestamptz
);
comment on table accounts.users is 'Staff accounts. Enrollees do not have accounts.';

create table accounts.password_reset_requests (
    id              uuid primary key default gen_random_uuid(),
    user_id         uuid not null references accounts.users (id) on delete cascade,
    status          text not null default 'PENDING'
                    check (status in ('PENDING', 'LINK_SENT', 'USED', 'EXPIRED', 'CANCELLED')),
    requested_at    timestamptz not null default now(),
    token_hash      text unique,    -- sha256 of the one-time link token; the token itself is never stored
    link_expires_at timestamptz,
    used_at         timestamptz,
    handled_by      uuid references accounts.users (id)
);
create index password_reset_requests_user_idx    on accounts.password_reset_requests (user_id);
create index password_reset_requests_handled_idx on accounts.password_reset_requests (handled_by);
comment on table accounts.password_reset_requests is 'Forgot-password requests. The admin sends the link by hand.';

-- 5. Security -----------------------------------------------------------------
create table security.sessions (
    id_hash      text primary key,   -- sha256 of the session cookie; the cookie itself is never stored
    user_id      uuid not null references accounts.users (id) on delete cascade,
    created_at   timestamptz not null default now(),
    last_seen_at timestamptz not null default now(),
    expires_at   timestamptz not null,
    revoked_at   timestamptz
);
create index sessions_user_idx on security.sessions (user_id);
comment on table security.sessions is 'Logged-in sessions. Expire after inactivity; can be revoked.';

create table security.login_throttle (
    throttle_key text primary key,   -- 'user:<username>' or 'ip:<address>'
    failures     integer not null default 0 check (failures >= 0),
    locked_until timestamptz,
    updated_at   timestamptz not null default now()
);
comment on table security.login_throttle is 'Wrong-password counts and lockouts, shared by every laptop.';

-- 6. Enrollment ---------------------------------------------------------------
create table enrollment.sections (
    id           bigint generated always as identity primary key,
    school_year  text not null check (school_year ~ '^[0-9]{4}-[0-9]{4}$'),
    grade_level  smallint not null check (grade_level in (11, 12)),
    section_name text not null check (length(trim(section_name)) > 0),
    room         text,
    electives    text,
    capacity     smallint not null check (capacity > 0),
    adviser_id   uuid references accounts.users (id) on delete set null,
    unique (school_year, grade_level, section_name)
);
create index sections_adviser_idx on enrollment.sections (adviser_id);
comment on table enrollment.sections is 'Class sections. An adviser sees only the sections assigned to them.';

create table enrollment.enrollments (
    id            uuid primary key default gen_random_uuid(),
    reference     text not null unique,                  -- e.g. ENR-2026-0001, made by the server
    lrn           text not null unique check (lrn ~ '^[0-9]{12}$'),
    school_year   text not null check (school_year ~ '^[0-9]{4}-[0-9]{4}$'),
    grade_level   smallint not null check (grade_level in (11, 12)),
    full_name     text not null,
    sex           text not null check (sex in ('MALE', 'FEMALE')),
    status        text not null default 'PENDING' check (status in ('PENDING', 'APPROVED', 'REJECTED')),
    section_id    bigint references enrollment.sections (id) on delete set null,
    answers       jsonb not null,                        -- every other answer on the form
    decision_note text,
    submitted_at  timestamptz not null default now(),
    decided_at    timestamptz,
    decided_by    uuid references accounts.users (id)
);
create index enrollments_section_idx on enrollment.enrollments (section_id);
create index enrollments_status_idx  on enrollment.enrollments (status);
create index enrollments_decided_idx on enrollment.enrollments (decided_by);
comment on table enrollment.enrollments is 'Enrollment forms. Enrollees can insert only; they cannot read them back.';

create table enrollment.requirement_checks (
    enrollment_id uuid not null references enrollment.enrollments (id) on delete cascade,
    requirement   text not null,                       -- e.g. 'PSA birth certificate', 'Report card'
    received      boolean not null default false,
    checked_by    uuid references accounts.users (id),
    checked_at    timestamptz not null default now(),
    primary key (enrollment_id, requirement)
);
create index requirement_checks_checked_idx on enrollment.requirement_checks (checked_by);
comment on table enrollment.requirement_checks is 'Which requirements the registrar has received, per enrollment.';

-- 7. Documents ----------------------------------------------------------------
create table documents.cards (
    id              uuid primary key default gen_random_uuid(),
    enrollment_id   uuid not null references enrollment.enrollments (id) on delete cascade,
    name            text not null check (length(trim(name)) between 1 and 120),
    link            text check (link ~ '^https?://[^[:space:]]+$'),
    file_name       text,                              -- name as uploaded, for display only
    file_path       text,                              -- location in the private storage bucket (server only)
    file_type       text check (file_type in ('application/pdf', 'image/jpeg', 'image/png')),
    file_size_bytes integer check (file_size_bytes between 1 and 10485760),
    created_by      uuid references accounts.users (id),
    created_at      timestamptz not null default now(),
    deleted_by      uuid references accounts.users (id),
    deleted_at      timestamptz                        -- soft delete: hidden, but never lost
);
create index cards_enrollment_idx on documents.cards (enrollment_id);
create index cards_created_by_idx on documents.cards (created_by);
create index cards_deleted_by_idx on documents.cards (deleted_by);
comment on table documents.cards is 'Document cards. Advisers never hard-delete; a delete only sets deleted_at.';

-- 8. Audit --------------------------------------------------------------------
create table audit.document_history (
    id            bigint generated always as identity primary key,
    card_id       uuid not null,                       -- no foreign key, so history survives a hard delete
    enrollment_id uuid not null,
    action        text not null check (action in
                  ('CREATED', 'RENAMED', 'LINK_CHANGED', 'FILE_UPLOADED', 'DELETED', 'RESTORED', 'ERASED')),
    actor_id      uuid,
    actor_role    text,
    before_state  jsonb,                               -- the card before this change
    after_state   jsonb,                               -- the card after this change
    happened_at   timestamptz not null default now()
);
create index document_history_card_idx       on audit.document_history (card_id, happened_at);
create index document_history_enrollment_idx on audit.document_history (enrollment_id);
comment on table audit.document_history is 'Every change to a document card. Lets a deleted card be recovered.';

create table audit.login_events (
    id          bigint generated always as identity primary key,
    username    text,
    ip_address  text,
    outcome     text not null check (outcome in ('SUCCESS', 'WRONG_PASSWORD', 'LOCKED', 'WRONG_ROLE', 'RESET_USED')),
    happened_at timestamptz not null default now()
);
comment on table audit.login_events is 'Sign-in attempts, for the admin to review.';

-- Writes the history row for every change to a card. It runs as the table owner so that
-- advisers cannot skip it, and it only writes to audit (never reads data for anyone).
create or replace function audit.record_card_change() returns trigger
language plpgsql security definer set search_path = '' as $$
declare
    act text;
begin
    if tg_op = 'INSERT' then
        act := 'CREATED';
    elsif tg_op = 'DELETE' then
        act := 'ERASED';
    elsif old.deleted_at is null and new.deleted_at is not null then
        act := 'DELETED';
    elsif old.deleted_at is not null and new.deleted_at is null then
        act := 'RESTORED';
    elsif old.name is distinct from new.name then
        act := 'RENAMED';
    elsif old.link is distinct from new.link then
        act := 'LINK_CHANGED';
    elsif old.file_path is distinct from new.file_path then
        act := 'FILE_UPLOADED';
    else
        return new;
    end if;

    insert into audit.document_history
        (card_id, enrollment_id, action, actor_id, actor_role, before_state, after_state)
    values (
        coalesce(new.id, old.id),
        coalesce(new.enrollment_id, old.enrollment_id),
        act,
        security.app_user_id(),
        security.app_role(),
        case when tg_op = 'INSERT' then null else to_jsonb(old) end,
        case when tg_op = 'DELETE' then null else to_jsonb(new) end
    );
    return coalesce(new, old);
end;
$$;

create trigger document_cards_history
    after insert or update or delete on documents.cards
    for each row execute function audit.record_card_change();

-- The server's database login. It has no bypass power, so RLS applies to it.
-- Set its password yourself in the SQL editor, never in a file:
--   alter role app_server with password '<a long random password>';
do $$
begin
    if not exists (select 1 from pg_roles where rolname = 'app_server') then
        create role app_server login nobypassrls noinherit;
    end if;
end
$$;

-- 9. Row Level Security: on and forced for every table ------------------------
alter table accounts.users                   enable row level security;
alter table accounts.password_reset_requests enable row level security;
alter table security.sessions                enable row level security;
alter table security.login_throttle          enable row level security;
alter table enrollment.sections              enable row level security;
alter table enrollment.enrollments           enable row level security;
alter table enrollment.requirement_checks    enable row level security;
alter table documents.cards                  enable row level security;
alter table audit.document_history           enable row level security;
alter table audit.login_events               enable row level security;

alter table accounts.users                   force row level security;
alter table accounts.password_reset_requests force row level security;
alter table security.sessions                force row level security;
alter table security.login_throttle          force row level security;
alter table enrollment.sections              force row level security;
alter table enrollment.enrollments           force row level security;
alter table enrollment.requirement_checks    force row level security;
alter table documents.cards                  force row level security;
alter table audit.document_history           force row level security;
alter table audit.login_events               force row level security;

-- 10. Policies -------------------------------------------------------------------
-- accounts.users
create policy users_read on accounts.users for select to app_server
    using (security.app_role() in ('ADMIN', 'SYSTEM') or id = security.app_user_id());
create policy users_admin_write on accounts.users for all to app_server
    using (security.app_role() = 'ADMIN') with check (security.app_role() = 'ADMIN');
create policy users_system_update on accounts.users for update to app_server
    using (security.app_role() = 'SYSTEM') with check (security.app_role() = 'SYSTEM');

-- accounts.password_reset_requests
create policy reset_admin on accounts.password_reset_requests for all to app_server
    using (security.app_role() = 'ADMIN') with check (security.app_role() = 'ADMIN');
create policy reset_system on accounts.password_reset_requests for all to app_server
    using (security.app_role() = 'SYSTEM') with check (security.app_role() = 'SYSTEM');

-- security.sessions and security.login_throttle
create policy sessions_manage on security.sessions for all to app_server
    using (security.app_role() in ('SYSTEM', 'ADMIN'))
    with check (security.app_role() in ('SYSTEM', 'ADMIN'));
create policy throttle_system on security.login_throttle for all to app_server
    using (security.app_role() = 'SYSTEM') with check (security.app_role() = 'SYSTEM');

-- enrollment.sections
create policy sections_read on enrollment.sections for select to app_server
    using (security.app_role() in ('ADMIN', 'REGISTRAR')
           or (security.app_role() = 'ADVISER' and adviser_id = security.app_user_id()));
create policy sections_admin_write on enrollment.sections for all to app_server
    using (security.app_role() = 'ADMIN') with check (security.app_role() = 'ADMIN');

-- enrollment.enrollments
-- The enrollee form inserts without RETURNING, so the server makes the reference itself.
create policy enrollments_public_submit on enrollment.enrollments for insert to app_server
    with check (security.app_role() = 'ENROLLEE' and status = 'PENDING'
                and section_id is null and decided_at is null and decided_by is null);
create policy enrollments_read on enrollment.enrollments for select to app_server
    using (security.app_role() in ('ADMIN', 'REGISTRAR')
           or (security.app_role() = 'ADVISER' and status = 'APPROVED'
               and section_id in (select s.id from enrollment.sections s)));
create policy enrollments_registrar_decide on enrollment.enrollments for update to app_server
    using (security.app_role() = 'REGISTRAR')
    with check (security.app_role() = 'REGISTRAR' and status in ('PENDING', 'APPROVED', 'REJECTED'));
create policy enrollments_admin_all on enrollment.enrollments for all to app_server
    using (security.app_role() = 'ADMIN') with check (security.app_role() = 'ADMIN');

-- enrollment.requirement_checks
create policy requirements_staff on enrollment.requirement_checks for all to app_server
    using (security.app_role() in ('ADMIN', 'REGISTRAR'))
    with check (security.app_role() in ('ADMIN', 'REGISTRAR'));

-- documents.cards
-- "Approved student in one of my sections" is the adviser's whole reach.
create policy cards_read on documents.cards for select to app_server
    using (
        (security.app_role() = 'REGISTRAR' and deleted_at is null and enrollment_id in (
            select e.id from enrollment.enrollments e where e.status = 'APPROVED'))
        or (security.app_role() = 'ADVISER' and enrollment_id in (
            select e.id from enrollment.enrollments e
            where e.status = 'APPROVED' and e.section_id in (select s.id from enrollment.sections s)))
    );
create policy cards_adviser_add on documents.cards for insert to app_server
    with check (security.app_role() = 'ADVISER'
                and created_by = security.app_user_id() and deleted_at is null
                and enrollment_id in (
                    select e.id from enrollment.enrollments e
                    where e.status = 'APPROVED' and e.section_id in (select s.id from enrollment.sections s)));
create policy cards_adviser_edit on documents.cards for update to app_server
    using (security.app_role() = 'ADVISER' and enrollment_id in (
        select e.id from enrollment.enrollments e
        where e.status = 'APPROVED' and e.section_id in (select s.id from enrollment.sections s)))
    with check (security.app_role() = 'ADVISER' and enrollment_id in (
        select e.id from enrollment.enrollments e
        where e.status = 'APPROVED' and e.section_id in (select s.id from enrollment.sections s)));
create policy cards_admin_all on documents.cards for all to app_server
    using (security.app_role() = 'ADMIN') with check (security.app_role() = 'ADMIN');
-- No DELETE policy for advisers: they can only soft-delete (set deleted_at).

-- audit.document_history: readable, never written by the app (only the trigger writes it)
create policy history_read on audit.document_history for select to app_server
    using (security.app_role() = 'ADMIN' or (security.app_role() = 'ADVISER' and enrollment_id in (
        select e.id from enrollment.enrollments e
        where e.status = 'APPROVED' and e.section_id in (select s.id from enrollment.sections s))));

-- audit.login_events
create policy login_events_write on audit.login_events for insert to app_server
    with check (security.app_role() = 'SYSTEM');
create policy login_events_admin_read on audit.login_events for select to app_server
    using (security.app_role() = 'ADMIN');

-- 11. Who may touch what at the database level --------------------------------
grant usage on schema accounts, security, enrollment, documents, audit to app_server;
grant select, insert, update, delete on all tables in schema accounts, security, enrollment, documents to app_server;
grant select, insert on audit.login_events to app_server;
grant select on audit.document_history to app_server;   -- no insert/update/delete: history is add-only
grant usage on all sequences in schema audit to app_server;

revoke execute on function security.app_role(), security.app_user_id(), audit.record_card_change() from public;
grant execute on function security.app_role(), security.app_user_id() to app_server;
