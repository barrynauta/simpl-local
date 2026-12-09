-- Offboarding service schema (D141 physical model). Runs as the schema owner (E104, D123).
CREATE TABLE attempt_start (
    id                  uuid PRIMARY KEY,
    participant_id      uuid NOT NULL,
    requested_by        varchar(255) NOT NULL,
    requested_at        timestamptz NOT NULL,
    reason              varchar(2000) NOT NULL,
    checks              jsonb NOT NULL,
    checks_passed       boolean NOT NULL,
    forced_request_id   uuid,
    forced_requested_by varchar(255),
    forced_confirmed_by varchar(255),
    lock_expires_at     timestamptz NOT NULL,
    created_at          timestamptz NOT NULL DEFAULT clock_timestamp()
);
CREATE INDEX attempt_start_participant ON attempt_start (participant_id, requested_at DESC);

CREATE TABLE attempt_end (
    attempt_id          uuid PRIMARY KEY REFERENCES attempt_start (id),
    participant_id      uuid NOT NULL,
    void                boolean NOT NULL DEFAULT false,
    result              varchar(16),
    participant_status  varchar(16),
    finished_at         timestamptz NOT NULL,
    revoked_credentials integer NOT NULL DEFAULT 0,
    failed_revocations  integer NOT NULL DEFAULT 0,
    disabled_accounts   integer NOT NULL DEFAULT 0,
    disabled_user_ids   jsonb NOT NULL DEFAULT '[]',
    failed_accounts     integer NOT NULL DEFAULT 0,
    recovered           boolean NOT NULL DEFAULT false,
    interruption_reason varchar(64),
    created_at          timestamptz NOT NULL DEFAULT clock_timestamp()
);
-- At most one COMPLETED or FORCED end entry per participant (OFFB-4/AC9, A39).
CREATE UNIQUE INDEX attempt_end_one_completion ON attempt_end (participant_id)
    WHERE result IN ('COMPLETED', 'FORCED') AND NOT void;

CREATE TABLE forced_request (
    id                      uuid PRIMARY KEY,
    participant_id          uuid NOT NULL,
    state                   varchar(16) NOT NULL,
    reason                  varchar(2000) NOT NULL,
    based_on_offboarding_id uuid NOT NULL,
    requested_by            varchar(255) NOT NULL,
    requested_at            timestamptz NOT NULL,
    expires_at              timestamptz NOT NULL,
    confirmed_by            varchar(255),
    offboarding_id          uuid,
    cancelled_by            varchar(255),
    updated_at              timestamptz NOT NULL DEFAULT clock_timestamp()
);
CREATE INDEX forced_request_participant ON forced_request (participant_id, requested_at DESC);
CREATE UNIQUE INDEX forced_request_one_pending ON forced_request (participant_id) WHERE state = 'PENDING';

CREATE TABLE participant_lock (
    participant_id uuid PRIMARY KEY,
    owner_token    uuid NOT NULL,
    expires_at     timestamptz NOT NULL
);

CREATE TABLE outbox (
    id             uuid PRIMARY KEY,
    attempt_id     uuid NOT NULL UNIQUE REFERENCES attempt_start (id),
    participant_id uuid NOT NULL,
    state          varchar(16) NOT NULL,
    recipient      varchar(255),
    organization   varchar(255),
    subject        text,
    body           text,
    correlation_id varchar(64),
    traceparent    varchar(64),
    created_at     timestamptz NOT NULL DEFAULT clock_timestamp(),
    sent_at        timestamptz
);
CREATE INDEX outbox_queued ON outbox (state) WHERE state = 'QUEUED';

CREATE TABLE shedlock (
    name       varchar(64) PRIMARY KEY,
    lock_until timestamptz NOT NULL,
    locked_at  timestamptz NOT NULL,
    locked_by  varchar(255) NOT NULL
);

-- Grants (E104, D123): the application role may insert and read attempt entries, never update or delete them.
REVOKE ALL ON attempt_start, attempt_end FROM PUBLIC;
GRANT SELECT, INSERT ON attempt_start, attempt_end TO offboarding;
GRANT SELECT, INSERT, UPDATE, DELETE ON forced_request, participant_lock, outbox, shedlock TO offboarding;

-- Audit retention (D123): only through this function, owned by the schema owner.
CREATE OR REPLACE FUNCTION purge_attempts(cutoff timestamptz) RETURNS integer
    LANGUAGE plpgsql SECURITY DEFINER SET search_path = public AS $$
DECLARE
    n integer;
BEGIN
    DELETE FROM outbox o USING attempt_start s WHERE o.attempt_id = s.id AND s.requested_at < cutoff;
    DELETE FROM attempt_end e USING attempt_start s WHERE e.attempt_id = s.id AND s.requested_at < cutoff;
    DELETE FROM attempt_start WHERE requested_at < cutoff
        AND NOT EXISTS (SELECT 1 FROM outbox o WHERE o.attempt_id = attempt_start.id);
    GET DIAGNOSTICS n = ROW_COUNT;
    RETURN n;
END;
$$;
REVOKE ALL ON FUNCTION purge_attempts(timestamptz) FROM PUBLIC;
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'offboarding_retention') THEN
        EXECUTE 'GRANT EXECUTE ON FUNCTION purge_attempts(timestamptz) TO offboarding_retention';
    END IF;
END;
$$;
