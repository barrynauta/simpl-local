--liquibase formatted sql

--changeset dome-bridge:001-discovery-configuration
CREATE TABLE discovery_configuration (
    id                    SMALLINT PRIMARY KEY DEFAULT 1 CHECK (id = 1),
    environment           TEXT        NOT NULL,
    version               INTEGER     NOT NULL CHECK (version >= 1),
    search_schema_version TEXT        NOT NULL,
    updated_at            TIMESTAMPTZ NOT NULL,
    updated_by            TEXT        NOT NULL
);
COMMENT ON TABLE discovery_configuration IS 'CDM DiscoveryConfiguration: one per data space (AD-03)';
--rollback DROP TABLE discovery_configuration;

--changeset dome-bridge:002-onboarding
CREATE TABLE onboarding (
    id                         SMALLINT PRIMARY KEY DEFAULT 1 CHECK (id = 1),
    state                      TEXT        NOT NULL CHECK (state IN ('REQUESTED', 'CLARIFICATION_REQUESTED', 'WITHDRAWN',
                                   'APPROVED', 'REJECTED', 'CONNECTED', 'DEACTIVATING', 'DEACTIVATED')),
    version                    INTEGER     NOT NULL CHECK (version >= 1),
    environment                TEXT        NOT NULL,
    display_name               TEXT        NOT NULL,
    description                TEXT,
    contact_email              TEXT        NOT NULL,
    website                    TEXT,
    dome_reference             TEXT,
    decision_note              TEXT,
    credential_secret_name     TEXT,
    publication_schema_version TEXT,
    profile_change_state       TEXT CHECK (profile_change_state IN ('PENDING', 'CONFIRMED', 'REFUSED')),
    profile_change_patch       TEXT,
    profile_change_note        TEXT,
    remaining_offerings        TEXT,
    secret_removal_required    BOOLEAN     NOT NULL DEFAULT FALSE,
    updated_at                 TIMESTAMPTZ NOT NULL
);
COMMENT ON TABLE onboarding IS 'CDM Onboarding with its value objects OnboardingProfile, PublicationConnection and ProfileChange';
--rollback DROP TABLE onboarding;

--changeset dome-bridge:003-offering
CREATE TABLE offering (
    ai_service_id      TEXT PRIMARY KEY,
    ai_service_version TEXT        NOT NULL,
    state              TEXT        NOT NULL CHECK (state IN ('PUBLISHING', 'PUBLISHED', 'ALIGNING', 'FAILED', 'WITHDRAWING',
                           'WITHDRAWN')),
    environment        TEXT        NOT NULL,
    dome_offering_id   TEXT,
    create_uncertain   BOOLEAN     NOT NULL DEFAULT FALSE,
    failure_reason     TEXT,
    attempts           INTEGER     NOT NULL DEFAULT 0,
    updated_at         TIMESTAMPTZ NOT NULL
);
COMMENT ON TABLE offering IS 'CDM Offering: the offering record of one AI service';
COMMENT ON COLUMN offering.create_uncertain IS 'A create may have reached DOME although no answer was read (V22)';
CREATE INDEX offering_state_idx ON offering (state);
--rollback DROP TABLE offering;

--changeset dome-bridge:004-work-item
CREATE TABLE work_item (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    kind            TEXT        NOT NULL CHECK (kind IN ('PUBLISH', 'ALIGN', 'WITHDRAW', 'DEACTIVATE')),
    ai_service_id   TEXT UNIQUE REFERENCES offering (ai_service_id),
    payload         TEXT,
    attempts        INTEGER     NOT NULL DEFAULT 0,
    lookup_attempts INTEGER     NOT NULL DEFAULT 0,
    create_sent     BOOLEAN     NOT NULL DEFAULT FALSE,
    last_error      TEXT,
    sweep_started   BOOLEAN     NOT NULL DEFAULT FALSE,
    audited         BOOLEAN     NOT NULL DEFAULT TRUE,
    requested_by    TEXT        NOT NULL,
    correlation_id  TEXT        NOT NULL,
    next_attempt_at TIMESTAMPTZ NOT NULL,
    lease_owner     TEXT,
    lease_until     TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL
);
CREATE UNIQUE INDEX work_item_one_deactivation_idx ON work_item (kind) WHERE kind = 'DEACTIVATE';
CREATE INDEX work_item_next_attempt_idx ON work_item (next_attempt_at);
--rollback DROP TABLE work_item;
