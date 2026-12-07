-- Offboarding store (E104). Owner role runs this migration; the application role 'offboarding' may insert
-- attempt entries but never update or delete them (m27, AD-12).

CREATE TABLE offboarding_entry (
    seq            BIGSERIAL PRIMARY KEY,
    offboarding_id UUID        NOT NULL,
    participant_id UUID        NOT NULL,
    kind           VARCHAR(8)  NOT NULL CHECK (kind IN ('START', 'END', 'VOID')),
    result         VARCHAR(16) CHECK (result IN ('COMPLETED', 'FORCED', 'STOPPED', 'INTERRUPTED')),
    lock_token     UUID,
    record         JSONB       NOT NULL,
    written_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX offboarding_entry_one_per_kind ON offboarding_entry (offboarding_id, kind);
-- at most one COMPLETED or FORCED end entry per participant (AD-16, M6)
CREATE UNIQUE INDEX offboarding_entry_one_success ON offboarding_entry (participant_id)
    WHERE kind = 'END' AND result IN ('COMPLETED', 'FORCED');
CREATE INDEX offboarding_entry_participant ON offboarding_entry (participant_id, kind);

CREATE TABLE participant_lock (
    participant_id UUID PRIMARY KEY,
    owner_token    UUID        NOT NULL,
    expires_at     TIMESTAMPTZ NOT NULL
);

CREATE TABLE email_outbox (
    offboarding_id UUID PRIMARY KEY,
    participant_id UUID        NOT NULL,
    state          VARCHAR(8)  NOT NULL CHECK (state IN ('HELD', 'QUEUED', 'SENT')),
    recipient      VARCHAR(255),
    organization   VARCHAR(255),
    subject        TEXT,
    body           TEXT,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);
-- one released e-mail per participant (AD-16, M6)
CREATE UNIQUE INDEX email_outbox_one_released ON email_outbox (participant_id) WHERE state IN ('QUEUED', 'SENT');
CREATE INDEX email_outbox_state ON email_outbox (state);

CREATE TABLE forced_request (
    id                      UUID PRIMARY KEY,
    participant_id          UUID          NOT NULL,
    state                   VARCHAR(10)   NOT NULL CHECK (state IN ('PENDING', 'CONFIRMED', 'CANCELLED', 'EXPIRED')),
    reason                  VARCHAR(2000) NOT NULL,
    based_on_offboarding_id UUID          NOT NULL,
    requested_by            VARCHAR(255)  NOT NULL,
    requested_at            TIMESTAMPTZ   NOT NULL,
    expires_at              TIMESTAMPTZ   NOT NULL,
    confirmed_by            VARCHAR(255),
    offboarding_id          UUID,
    cancelled_by            VARCHAR(255)
);
-- one pending request per participant (AD-20, Q103)
CREATE UNIQUE INDEX forced_request_one_pending ON forced_request (participant_id) WHERE state = 'PENDING';
CREATE INDEX forced_request_participant ON forced_request (participant_id, requested_at);

GRANT SELECT, INSERT ON offboarding_entry TO offboarding;
GRANT USAGE, SELECT ON SEQUENCE offboarding_entry_seq_seq TO offboarding;
GRANT SELECT, INSERT, UPDATE, DELETE ON participant_lock, email_outbox, forced_request TO offboarding;
