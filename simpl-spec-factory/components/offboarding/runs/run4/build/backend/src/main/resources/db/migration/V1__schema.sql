-- Offboarding service schema (owner role runs this migration; the application role 'offboarding'
-- may insert and read attempt entries but never update or delete them, E104, m27, D123).

CREATE TABLE attempt_start (
    id                 uuid PRIMARY KEY,
    participant_id     uuid         NOT NULL,
    requested_by       varchar(255) NOT NULL,
    requested_at       timestamptz  NOT NULL,
    started_at_system  timestamptz  NOT NULL DEFAULT now(),
    reason             varchar(2000) NOT NULL,
    checks             jsonb        NOT NULL,
    checks_passed      boolean      NOT NULL,
    forced_request_id  uuid,
    forced_requested_by varchar(255),
    forced_confirmed_by varchar(255),
    forced_reason      varchar(2000),
    correlation_id     varchar(64)
);
CREATE INDEX attempt_start_participant_idx ON attempt_start (participant_id, requested_at DESC);

CREATE TABLE attempt_end (
    offboarding_id      uuid PRIMARY KEY REFERENCES attempt_start (id),
    participant_id      uuid        NOT NULL,
    void                boolean     NOT NULL DEFAULT false,
    result              varchar(16),
    participant_status  varchar(16),
    finished_at         timestamptz NOT NULL,
    revoked_credentials integer     NOT NULL DEFAULT 0,
    failed_revocations  integer     NOT NULL DEFAULT 0,
    disabled_accounts   integer     NOT NULL DEFAULT 0,
    disabled_user_ids   jsonb       NOT NULL DEFAULT '[]'::jsonb,
    failed_accounts     integer     NOT NULL DEFAULT 0,
    recovered           boolean     NOT NULL DEFAULT false,
    interruption_reason varchar(32),
    CONSTRAINT attempt_end_result_chk CHECK (void OR result IN ('COMPLETED', 'STOPPED', 'INTERRUPTED', 'FORCED'))
);
-- At most one COMPLETED or FORCED end entry per participant (AD-16, M6, A39).
CREATE UNIQUE INDEX attempt_end_one_completion ON attempt_end (participant_id) WHERE result IN ('COMPLETED', 'FORCED');
CREATE INDEX attempt_end_participant_idx ON attempt_end (participant_id);

CREATE TABLE offboarding_lock (
    participant_id uuid PRIMARY KEY,
    owner          uuid        NOT NULL,
    expires_at     timestamptz NOT NULL
);

CREATE TABLE outbox (
    offboarding_id   uuid PRIMARY KEY REFERENCES attempt_start (id),
    participant_id   uuid         NOT NULL,
    event_id         uuid         NOT NULL,
    state            varchar(16)  NOT NULL,
    organization     varchar(255),
    recipient        varchar(255),
    subject          text,
    body             text,
    correlation_id   varchar(64),
    traceparent      varchar(64),
    created_at       timestamptz  NOT NULL DEFAULT now(),
    sent_at          timestamptz,
    CONSTRAINT outbox_state_chk CHECK (state IN ('HELD', 'QUEUED', 'SENT', 'NO_ADDRESS', 'DROPPED'))
);
-- At most one e-mail per participant (M6).
CREATE UNIQUE INDEX outbox_one_email ON outbox (participant_id) WHERE state IN ('QUEUED', 'SENT');
CREATE INDEX outbox_queued_idx ON outbox (created_at) WHERE state = 'QUEUED';

CREATE TABLE forced_request (
    id                      uuid PRIMARY KEY,
    participant_id          uuid          NOT NULL,
    state                   varchar(16)   NOT NULL,
    reason                  varchar(2000) NOT NULL,
    based_on_offboarding_id uuid          NOT NULL,
    requested_by            varchar(255)  NOT NULL,
    requested_at            timestamptz   NOT NULL,
    expires_at              timestamptz   NOT NULL,
    confirmed_by            varchar(255),
    cancelled_by            varchar(255),
    offboarding_id          uuid,
    CONSTRAINT forced_request_state_chk CHECK (state IN ('PENDING', 'CONFIRMED', 'CANCELLED', 'EXPIRED'))
);
-- At most one pending forced request per participant (Q103, AD-20).
CREATE UNIQUE INDEX forced_request_one_pending ON forced_request (participant_id) WHERE state = 'PENDING';
CREATE INDEX forced_request_participant_idx ON forced_request (participant_id, requested_at DESC);

-- Audit retention (D123): only this function deletes attempt entries. It runs with the owner's rights.
CREATE FUNCTION purge_attempts(cutoff timestamptz) RETURNS integer
    LANGUAGE plpgsql SECURITY DEFINER SET search_path = public AS $$
DECLARE
    n integer;
BEGIN
    DELETE FROM outbox o USING attempt_start s
     WHERE o.offboarding_id = s.id AND s.requested_at < cutoff;
    DELETE FROM attempt_end e USING attempt_start s
     WHERE e.offboarding_id = s.id AND s.requested_at < cutoff;
    DELETE FROM attempt_start s
     WHERE s.requested_at < cutoff
       AND NOT EXISTS (SELECT 1 FROM attempt_end e WHERE e.offboarding_id = s.id);
    GET DIAGNOSTICS n = ROW_COUNT;
    RETURN n;
END;
$$;

REVOKE ALL ON FUNCTION purge_attempts(timestamptz) FROM PUBLIC;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'offboarding') THEN
        GRANT USAGE ON SCHEMA public TO offboarding;
        GRANT SELECT, INSERT ON attempt_start, attempt_end TO offboarding;
        GRANT SELECT, INSERT, UPDATE, DELETE ON offboarding_lock, outbox, forced_request TO offboarding;
    END IF;
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'offboarding_retention') THEN
        GRANT USAGE ON SCHEMA public TO offboarding_retention;
        GRANT EXECUTE ON FUNCTION purge_attempts(timestamptz) TO offboarding_retention;
    END IF;
END
$$;
