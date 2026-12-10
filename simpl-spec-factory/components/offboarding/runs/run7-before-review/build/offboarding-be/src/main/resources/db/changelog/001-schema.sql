--liquibase formatted sql

--changeset offboarding:001-tables
create table attempt_start (
    id                  uuid primary key,
    participant_id      uuid not null,
    requested_by        varchar(255) not null,
    requested_at        timestamptz not null,
    reason              varchar(2000) not null,
    checks              jsonb not null,
    checks_passed       boolean not null,
    forced_request_id   uuid,
    forced_requested_by varchar(255),
    forced_confirmed_by varchar(255),
    forced_reason       varchar(2000),
    correlation_id      varchar(64),
    created_at          timestamptz not null default now()
);
create index attempt_start_participant on attempt_start (participant_id, requested_at desc);

create table attempt_end (
    attempt_id          uuid primary key references attempt_start (id),
    participant_id      uuid not null,
    result              varchar(16) not null,
    finished_at         timestamptz not null,
    participant_status  varchar(16) not null,
    revoked_credentials integer not null,
    failed_revocations  integer not null,
    disabled_accounts   integer not null,
    disabled_user_ids   jsonb not null,
    failed_accounts     integer not null,
    recovered           boolean not null,
    interruption_reason varchar(64),
    created_at          timestamptz not null default now()
);
create unique index attempt_end_one_completion on attempt_end (participant_id) where result in ('COMPLETED', 'FORCED');
create index attempt_end_finished on attempt_end (finished_at);

create table recovery_try (
    attempt_id uuid primary key references attempt_start (id),
    last_try   timestamptz not null
);

create table participant_lock (
    participant_id uuid primary key,
    owner_token    uuid not null,
    expires_at     timestamptz not null
);

create table forced_request (
    id                      uuid primary key,
    participant_id          uuid not null,
    state                   varchar(16) not null,
    reason                  varchar(2000) not null,
    based_on_offboarding_id uuid not null,
    requested_by            varchar(255) not null,
    requested_at            timestamptz not null,
    expires_at              timestamptz not null,
    confirmed_by            varchar(255),
    offboarding_id          uuid,
    cancelled_by            varchar(255),
    updated_at              timestamptz not null default now()
);
create unique index forced_request_one_pending on forced_request (participant_id) where state = 'PENDING';
create index forced_request_participant on forced_request (participant_id, requested_at desc);
create index forced_request_pending_expiry on forced_request (expires_at) where state = 'PENDING';

create table email_outbox (
    attempt_id     uuid primary key references attempt_start (id),
    participant_id uuid not null,
    event_id       uuid not null,
    state          varchar(16) not null,
    recipient      varchar(255),
    organization   varchar(255),
    subject        text,
    body           text,
    correlation_id varchar(64),
    tries          integer not null default 0,
    last_try       timestamptz,
    sent_at        timestamptz,
    created_at     timestamptz not null default now()
);
create unique index email_outbox_one_email on email_outbox (participant_id) where state in ('QUEUED', 'SENT');
create index email_outbox_queued on email_outbox (last_try nulls first) where state = 'QUEUED';

create table shedlock (
    name       varchar(64) primary key,
    lock_until timestamptz not null,
    locked_at  timestamptz not null,
    locked_by  varchar(255) not null
);

--changeset offboarding:001-grants
grant select, insert on attempt_start, attempt_end to ${appRole};
grant select, insert, update, delete on recovery_try, participant_lock, forced_request, email_outbox, shedlock to ${appRole};

--changeset offboarding:001-purge splitStatements:false
create function purge_attempts(cutoff timestamptz) returns integer
    language plpgsql security definer set search_path = public as
$$
declare
    purged integer;
begin
    delete from email_outbox where attempt_id in (select attempt_id from attempt_end where finished_at < cutoff);
    delete from recovery_try where attempt_id in (select attempt_id from attempt_end where finished_at < cutoff);
    with ended as (delete from attempt_end where finished_at < cutoff returning attempt_id),
         started as (delete from attempt_start where id in (select attempt_id from ended) returning id)
    select count(*) into purged from started;
    return purged;
end
$$;
revoke all on function purge_attempts(timestamptz) from public;
grant execute on function purge_attempts(timestamptz) to ${retentionRole};
