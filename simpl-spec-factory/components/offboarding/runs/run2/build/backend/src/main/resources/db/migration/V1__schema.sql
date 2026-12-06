-- Offboarding service store (E104). Run by the owner role; the application role gets only what it needs:
-- attempt entries are insert-only (AD-12, AD-24, m27).

DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = '${appUser}') THEN
    EXECUTE format('CREATE ROLE %I LOGIN PASSWORD %L', '${appUser}', '${appPassword}');
  ELSE
    EXECUTE format('ALTER ROLE %I LOGIN PASSWORD %L', '${appUser}', '${appPassword}');
  END IF;
END
$$;

-- Start entry of an attempt: written before any change (or together with the end entry for STOPPED).
CREATE TABLE attempt_start (
    id               UUID PRIMARY KEY,
    participant_id   UUID        NOT NULL,
    requested_by     VARCHAR(255) NOT NULL,
    requested_at     TIMESTAMPTZ NOT NULL,
    reason           VARCHAR(2000) NOT NULL,
    checks           JSONB       NOT NULL,
    proceeds         BOOLEAN     NOT NULL,
    lock_owner       UUID,
    forced_request   JSONB,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX attempt_start_participant ON attempt_start (participant_id, requested_at DESC);

-- End entry: written once when the attempt ends; void closes a start entry that changed nothing.
CREATE TABLE attempt_end (
    attempt_id          UUID PRIMARY KEY REFERENCES attempt_start (id),
    participant_id      UUID        NOT NULL,
    finished_at         TIMESTAMPTZ NOT NULL,
    result              VARCHAR(20),
    participant_status  VARCHAR(20),
    revoked_credentials INTEGER     NOT NULL DEFAULT 0,
    failed_revocations  INTEGER     NOT NULL DEFAULT 0,
    disabled_user_ids   JSONB       NOT NULL DEFAULT '[]'::jsonb,
    failed_accounts     INTEGER     NOT NULL DEFAULT 0,
    recovered           BOOLEAN     NOT NULL DEFAULT FALSE,
    interruption_reason VARCHAR(40),
    void                BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);
-- At most one COMPLETED or FORCED end entry per participant (AD-16, M6).
CREATE UNIQUE INDEX attempt_end_one_completion ON attempt_end (participant_id)
    WHERE result IN ('COMPLETED', 'FORCED');

-- E-mail outbox (AD-13): HELD with the start entry, then QUEUED, SENT, NO_ADDRESS or DROPPED.
CREATE TABLE email_outbox (
    attempt_id     UUID PRIMARY KEY REFERENCES attempt_start (id),
    participant_id UUID        NOT NULL,
    state          VARCHAR(20) NOT NULL,
    recipient      VARCHAR(255),
    organization   VARCHAR(255),
    subject        TEXT,
    body           TEXT,
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);
-- At most one e-mail per participant (AD-16, M6).
CREATE UNIQUE INDEX email_outbox_one_mail ON email_outbox (participant_id)
    WHERE state IN ('QUEUED', 'SENT');
CREATE INDEX email_outbox_queued ON email_outbox (state) WHERE state = 'QUEUED';

-- Per-participant lock with owner token and expiry (AD-16, C19).
CREATE TABLE participant_lock (
    participant_id UUID PRIMARY KEY,
    owner          UUID        NOT NULL,
    expires_at     TIMESTAMPTZ NOT NULL
);

-- Forced off-boarding requests (AD-20).
CREATE TABLE forced_request (
    id                      UUID PRIMARY KEY,
    participant_id          UUID          NOT NULL,
    state                   VARCHAR(20)   NOT NULL,
    reason                  VARCHAR(2000) NOT NULL,
    based_on_offboarding_id UUID          NOT NULL,
    requested_by            VARCHAR(255)  NOT NULL,
    requested_at            TIMESTAMPTZ   NOT NULL,
    expires_at              TIMESTAMPTZ   NOT NULL,
    confirmed_by            VARCHAR(255),
    offboarding_id          UUID,
    cancelled_by            VARCHAR(255)
);
CREATE UNIQUE INDEX forced_request_one_pending ON forced_request (participant_id) WHERE state = 'PENDING';
CREATE INDEX forced_request_participant ON forced_request (participant_id, requested_at DESC);

GRANT USAGE ON SCHEMA public TO ${appUser};
GRANT SELECT, INSERT ON attempt_start, attempt_end TO ${appUser};
GRANT SELECT, INSERT, UPDATE ON email_outbox TO ${appUser};
GRANT SELECT, INSERT, UPDATE, DELETE ON participant_lock TO ${appUser};
GRANT SELECT, INSERT, UPDATE ON forced_request TO ${appUser};
