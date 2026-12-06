-- Offboarding store (E104, D123). Run by the owner role; the application role gets least privilege.
create table attempt_start (
    id               uuid primary key,
    participant_id   uuid         not null,
    requested_by     varchar(255) not null,
    requested_at     timestamptz  not null,
    reason           varchar(2000) not null,
    checks           jsonb        not null,
    forced_request   jsonb,
    lock_owner       uuid         not null,
    organization     varchar(255),
    started_at       timestamptz  not null
);
create index attempt_start_participant on attempt_start (participant_id, requested_at desc);

create table attempt_end (
    id                    uuid primary key references attempt_start (id),
    participant_id        uuid        not null,
    kind                  varchar(16) not null check (kind in ('RECORDED', 'VOID')),
    finished_at           timestamptz not null,
    result                varchar(16),
    participant_status    varchar(16),
    revoked_credentials   integer     not null default 0,
    failed_revocations    integer     not null default 0,
    disabled_user_ids     jsonb       not null default '[]',
    failed_accounts       integer     not null default 0,
    recovered             boolean     not null default false,
    interruption_reason   varchar(40),
    completed_participant uuid unique
);
create index attempt_end_participant on attempt_end (participant_id, finished_at desc);

create table participant_lock (
    participant_id uuid primary key,
    owner          uuid        not null,
    expires_at     timestamptz not null
);

create table forced_request (
    id              uuid primary key,
    participant_id  uuid          not null,
    state           varchar(16)   not null,
    reason          varchar(2000) not null,
    based_on        uuid          not null,
    requested_by    varchar(255)  not null,
    requested_at    timestamptz   not null,
    expires_at      timestamptz   not null,
    confirmed_by    varchar(255),
    offboarding_id  uuid,
    cancelled_by    varchar(255)
);
create unique index forced_request_one_pending on forced_request (participant_id) where state = 'PENDING';
create index forced_request_participant on forced_request (participant_id, requested_at desc);

create table email_outbox (
    offboarding_id uuid primary key,
    participant_id uuid        not null,
    state          varchar(16) not null check (state in ('HELD', 'QUEUED', 'SENT', 'DROPPED', 'NO_ADDRESS')),
    recipient      varchar(255),
    organization   varchar(255),
    subject        text,
    body           text,
    correlation_id varchar(64),
    created_at     timestamptz not null,
    sent_at        timestamptz
);
create unique index email_outbox_one_mail on email_outbox (participant_id) where state in ('QUEUED', 'SENT');

create table job_lock (
    name       varchar(64) primary key,
    owner      uuid        not null,
    expires_at timestamptz not null
);

-- Retention (D123): only this function deletes attempt entries; it runs with the owner's rights.
create function purge_attempts(cutoff timestamptz) returns integer
    language plpgsql security definer set search_path = public as
$$
declare
    n integer;
begin
    with gone as (
        delete from attempt_end e where e.finished_at < cutoff returning e.id
    )
    delete from attempt_start s where s.id in (select id from gone);
    get diagnostics n = row_count;
    delete from email_outbox o where o.created_at < cutoff and o.state in ('SENT', 'DROPPED', 'NO_ADDRESS');
    return n;
end;
$$;
revoke all on function purge_attempts(timestamptz) from public;

do $$
begin
    if exists (select 1 from pg_roles where rolname = 'offboarding_app') then
        grant usage on schema public to offboarding_app;
        grant select, insert on attempt_start, attempt_end to offboarding_app;
        grant select, insert, update, delete on participant_lock, job_lock to offboarding_app;
        grant select, insert, update on forced_request, email_outbox to offboarding_app;
    end if;
    if exists (select 1 from pg_roles where rolname = 'offboarding_retention') then
        grant usage on schema public to offboarding_retention;
        grant execute on function purge_attempts(timestamptz) to offboarding_retention;
    end if;
end
$$;
