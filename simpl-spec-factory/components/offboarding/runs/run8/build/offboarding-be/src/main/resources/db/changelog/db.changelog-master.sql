--liquibase formatted sql

--changeset offboarding:1-tables
CREATE TABLE attempt_start (
    id                  uuid PRIMARY KEY,
    participant_id      uuid          NOT NULL,
    requested_by        varchar(255)  NOT NULL,
    requested_at        timestamptz   NOT NULL,
    reason              varchar(2000) NOT NULL,
    checks              jsonb         NOT NULL,
    forced_request_id   uuid,
    forced_requested_by varchar(255),
    forced_confirmed_by varchar(255),
    forced_reason       varchar(2000),
    lock_token          uuid,
    before_changes      boolean       NOT NULL
);
CREATE INDEX attempt_start_participant ON attempt_start (participant_id, requested_at DESC);

CREATE TABLE attempt_end (
    attempt_id          uuid PRIMARY KEY REFERENCES attempt_start (id),
    participant_id      uuid        NOT NULL,
    result              varchar(16) NOT NULL CHECK (result IN ('COMPLETED', 'FORCED', 'STOPPED', 'INTERRUPTED', 'VOID')),
    participant_status  varchar(16),
    finished_at         timestamptz NOT NULL,
    revoked_credentials integer     NOT NULL CHECK (revoked_credentials >= 0),
    failed_revocations  integer     NOT NULL CHECK (failed_revocations >= 0),
    disabled_accounts   integer     NOT NULL CHECK (disabled_accounts >= 0),
    disabled_user_ids   jsonb       NOT NULL,
    failed_accounts     integer     NOT NULL CHECK (failed_accounts >= 0),
    recovered           boolean     NOT NULL DEFAULT false,
    interruption_reason varchar(32)
);
CREATE UNIQUE INDEX attempt_end_one_completion ON attempt_end (participant_id) WHERE result IN ('COMPLETED', 'FORCED');

CREATE TABLE participant_lock (
    participant_id uuid PRIMARY KEY,
    owner_token    uuid        NOT NULL,
    expires_at     timestamptz NOT NULL
);

CREATE TABLE forced_request (
    id                      uuid PRIMARY KEY,
    participant_id          uuid          NOT NULL,
    state                   varchar(16)   NOT NULL CHECK (state IN ('PENDING', 'CONFIRMED', 'CANCELLED', 'EXPIRED')),
    reason                  varchar(2000) NOT NULL,
    based_on_offboarding_id uuid          NOT NULL,
    requested_by            varchar(255)  NOT NULL,
    requested_at            timestamptz   NOT NULL,
    expires_at              timestamptz   NOT NULL,
    confirmed_by            varchar(255),
    offboarding_id          uuid,
    cancelled_by            varchar(255)
);
CREATE UNIQUE INDEX forced_request_one_pending ON forced_request (participant_id) WHERE state = 'PENDING';
CREATE INDEX forced_request_participant ON forced_request (participant_id, requested_at DESC);

CREATE TABLE email_outbox (
    event_id       uuid PRIMARY KEY,
    attempt_id     uuid        NOT NULL UNIQUE,
    participant_id uuid        NOT NULL,
    state          varchar(16) NOT NULL CHECK (state IN ('HELD', 'QUEUED', 'SENT', 'DROPPED')),
    recipient      varchar(255),
    organization   varchar(255),
    subject        text,
    message        text,
    correlation_id varchar(64),
    traceparent    varchar(64),
    created_at     timestamptz NOT NULL,
    last_try_at    timestamptz,
    tries          integer     NOT NULL DEFAULT 0,
    sent_at        timestamptz
);
CREATE UNIQUE INDEX email_outbox_one_per_participant ON email_outbox (participant_id) WHERE state IN ('QUEUED', 'SENT');
CREATE INDEX email_outbox_queued ON email_outbox (last_try_at NULLS FIRST, created_at) WHERE state = 'QUEUED';

CREATE TABLE shedlock (
    name       varchar(64)  PRIMARY KEY,
    lock_until timestamp    NOT NULL,
    locked_at  timestamp    NOT NULL,
    locked_by  varchar(255) NOT NULL
);

--changeset offboarding:2-grants
GRANT SELECT, INSERT ON attempt_start, attempt_end TO ${appRole};
GRANT SELECT, INSERT, UPDATE, DELETE ON participant_lock, forced_request, email_outbox, shedlock TO ${appRole};

--changeset offboarding:3-purge splitStatements:false
CREATE FUNCTION purge_attempts(cutoff timestamptz) RETURNS integer
    LANGUAGE plpgsql SECURITY DEFINER SET search_path = public AS $$
DECLARE
    purged integer;
BEGIN
    DELETE FROM email_outbox o USING attempt_start s
     WHERE o.attempt_id = s.id AND s.requested_at < cutoff;
    DELETE FROM attempt_end e USING attempt_start s
     WHERE e.attempt_id = s.id AND s.requested_at < cutoff;
    DELETE FROM attempt_start WHERE requested_at < cutoff
       AND NOT EXISTS (SELECT 1 FROM attempt_end e WHERE e.attempt_id = attempt_start.id);
    GET DIAGNOSTICS purged = ROW_COUNT;
    RETURN purged;
END
$$;
REVOKE ALL ON FUNCTION purge_attempts(timestamptz) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION purge_attempts(timestamptz) TO ${retentionRole};
