-- Onboarding schema (owned by this component only, MSV-02).
-- Traceability to the CDM (input/cdm/onboarding-be-6b7b9d1.md) is in docs/architecture.md.

CREATE TABLE participant_type (
    id    UUID PRIMARY KEY,
    value VARCHAR(64)  NOT NULL UNIQUE,
    label VARCHAR(255) NOT NULL
);

CREATE TABLE onboarding_status (
    id    UUID PRIMARY KEY,
    value VARCHAR(32)  NOT NULL UNIQUE,
    label VARCHAR(255) NOT NULL
);

CREATE TABLE mime_type (
    id          UUID PRIMARY KEY,
    value       VARCHAR(255) NOT NULL UNIQUE,
    description VARCHAR(255) NOT NULL
);

CREATE TABLE onboarding_template (
    id                       UUID PRIMARY KEY,
    participant_type_id      UUID         NOT NULL UNIQUE REFERENCES participant_type (id),
    description              VARCHAR(255) NOT NULL,
    expiration_timeframe     BIGINT       NOT NULL,
    expiration_unit          VARCHAR(16)  NOT NULL,
    application_instructions TEXT,
    created_at               TIMESTAMPTZ  NOT NULL,
    updated_at               TIMESTAMPTZ  NOT NULL
);

CREATE TABLE document_template (
    id           UUID PRIMARY KEY,
    template_id  UUID         NOT NULL REFERENCES onboarding_template (id) ON DELETE CASCADE,
    position     INT          NOT NULL,
    name         VARCHAR(255) NOT NULL,
    description  VARCHAR(255) NOT NULL,
    mandatory    BOOLEAN      NOT NULL,
    mime_type_id UUID         NOT NULL REFERENCES mime_type (id),
    type         VARCHAR(16)  NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL,
    updated_at   TIMESTAMPTZ  NOT NULL
);

CREATE TABLE template_identity_attribute (
    template_id UUID         NOT NULL REFERENCES onboarding_template (id) ON DELETE CASCADE,
    position    INT          NOT NULL,
    code        VARCHAR(255) NOT NULL,
    PRIMARY KEY (template_id, position)
);

CREATE TABLE validation_rule (
    id                   UUID PRIMARY KEY,
    template_id          UUID         NOT NULL REFERENCES onboarding_template (id) ON DELETE CASCADE,
    parent_id            UUID REFERENCES validation_rule (id) ON DELETE CASCADE,
    position             INT          NOT NULL,
    rule_type            VARCHAR(32)  NOT NULL,
    name                 VARCHAR(255) NOT NULL,
    description          VARCHAR(500) NOT NULL,
    valid_since          TIMESTAMPTZ,
    valid_to             TIMESTAMPTZ,
    active               BOOLEAN      NOT NULL,
    for_approval         BOOLEAN      NOT NULL,
    required             BOOLEAN      NOT NULL,
    document_template_id UUID REFERENCES document_template (id) ON DELETE CASCADE,
    validation_uri       TEXT,
    strategy             VARCHAR(16),
    eidas_person_type    VARCHAR(32),
    eidas_attribute_id   UUID,
    eidas_condition      VARCHAR(16),
    eidas_value          TEXT,
    created_at           TIMESTAMPTZ  NOT NULL,
    updated_at           TIMESTAMPTZ  NOT NULL
);
CREATE INDEX validation_rule_template_idx ON validation_rule (template_id);

CREATE TABLE onboarding_request (
    id                      UUID PRIMARY KEY,
    version                 BIGINT       NOT NULL DEFAULT 0,
    status                  VARCHAR(32)  NOT NULL,
    participant_type_id     UUID         NOT NULL REFERENCES participant_type (id),
    template_id             UUID         NOT NULL REFERENCES onboarding_template (id),
    organization            VARCHAR(255) NOT NULL,
    contact_email           VARCHAR(255) NOT NULL,
    applicant_sub           VARCHAR(255) NOT NULL,
    applicant_username      VARCHAR(255),
    applicant_first_name    VARCHAR(255),
    applicant_last_name     VARCHAR(255),
    applicant_email         VARCHAR(255),
    applicant_realm         VARCHAR(255),
    auth_provider           VARCHAR(32)  NOT NULL,
    rejection_cause         VARCHAR(255),
    expiration_timeframe    BIGINT       NOT NULL,
    expiration_unit         VARCHAR(16)  NOT NULL,
    participant_id          UUID,
    credential_id           VARCHAR(255),
    created_at              TIMESTAMPTZ  NOT NULL,
    updated_at              TIMESTAMPTZ  NOT NULL,
    last_status_update_at   TIMESTAMPTZ  NOT NULL,
    retention_attempt_at    TIMESTAMPTZ
);
CREATE INDEX onboarding_request_status_idx ON onboarding_request (status, last_status_update_at);
CREATE INDEX onboarding_request_applicant_idx ON onboarding_request (applicant_sub);

CREATE TABLE request_identity_attribute (
    request_id UUID         NOT NULL REFERENCES onboarding_request (id) ON DELETE CASCADE,
    position   INT          NOT NULL,
    code       VARCHAR(255) NOT NULL,
    PRIMARY KEY (request_id, position)
);

CREATE TABLE request_document (
    id                   UUID PRIMARY KEY,
    request_id           UUID         NOT NULL REFERENCES onboarding_request (id) ON DELETE CASCADE,
    position             INT          NOT NULL,
    document_template_id UUID,
    template_name        VARCHAR(255),
    template_description VARCHAR(255),
    description          VARCHAR(255),
    mandatory            BOOLEAN      NOT NULL,
    mime_type_id         UUID,
    mime_value           VARCHAR(255),
    mime_description     VARCHAR(255),
    type                 VARCHAR(16)  NOT NULL,
    filename             VARCHAR(255),
    content              BYTEA,
    filesize             BIGINT,
    content_version      INT          NOT NULL DEFAULT 0,
    requested_by_notary  BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at           TIMESTAMPTZ  NOT NULL,
    updated_at           TIMESTAMPTZ  NOT NULL
);
CREATE INDEX request_document_request_idx ON request_document (request_id);

CREATE TABLE request_comment (
    id         UUID PRIMARY KEY,
    request_id UUID         NOT NULL REFERENCES onboarding_request (id) ON DELETE CASCADE,
    author     VARCHAR(255) NOT NULL,
    content    TEXT         NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL,
    updated_at TIMESTAMPTZ  NOT NULL
);
CREATE INDEX request_comment_request_idx ON request_comment (request_id);

-- Snapshot of the template's rules, taken at request creation (D8), with the execution state of each top-level rule.
CREATE TABLE request_rule (
    id                  UUID PRIMARY KEY,
    -- Set on top-level rules only; children are reached through parent_id.
    request_id          UUID REFERENCES onboarding_request (id) ON DELETE CASCADE,
    parent_id           UUID REFERENCES request_rule (id) ON DELETE CASCADE,
    position            INT          NOT NULL,
    source_rule_id      UUID,
    rule_type           VARCHAR(32)  NOT NULL,
    name                VARCHAR(255) NOT NULL,
    description         VARCHAR(500) NOT NULL,
    for_approval        BOOLEAN      NOT NULL,
    required            BOOLEAN      NOT NULL,
    document_id         UUID REFERENCES request_document (id) ON DELETE SET NULL,
    validation_uri      TEXT,
    strategy            VARCHAR(16),
    eidas_person_type   VARCHAR(32),
    eidas_attribute_id  UUID,
    eidas_condition     VARCHAR(16),
    eidas_value         TEXT,
    status              VARCHAR(32)  NOT NULL,
    remarks             TEXT,
    execution_start     TIMESTAMPTZ,
    execution_end       TIMESTAMPTZ,
    evaluated_signature TEXT
);
CREATE INDEX request_rule_request_idx ON request_rule (request_id);
CREATE INDEX request_rule_source_idx ON request_rule (source_rule_id);

CREATE TABLE account_deletion (
    sub             VARCHAR(255) PRIMARY KEY,
    username        VARCHAR(255),
    realm           VARCHAR(255),
    requested_at    TIMESTAMPTZ NOT NULL,
    last_attempt_at TIMESTAMPTZ,
    attempts        INT         NOT NULL DEFAULT 0
);

CREATE TABLE shedlock (
    name       VARCHAR(64)  NOT NULL PRIMARY KEY,
    lock_until TIMESTAMP    NOT NULL,
    locked_at  TIMESTAMP    NOT NULL,
    locked_by  VARCHAR(255) NOT NULL
);

-- Reference data
INSERT INTO participant_type (id, value, label) VALUES
    ('6a1d8f3e-6c1e-4c9a-9a71-0c1f6e5b0001', 'CONSUMER', 'Consumer'),
    ('6a1d8f3e-6c1e-4c9a-9a71-0c1f6e5b0002', 'DATA_PROVIDER', 'Data Provider'),
    ('6a1d8f3e-6c1e-4c9a-9a71-0c1f6e5b0003', 'INFRASTRUCTURE_PROVIDER', 'Infrastructure Provider'),
    ('6a1d8f3e-6c1e-4c9a-9a71-0c1f6e5b0004', 'APPLICATION_PROVIDER', 'Application Provider');

INSERT INTO onboarding_status (id, value, label) VALUES
    ('5b2e9a4f-7d2f-4dab-8b82-1d2a7f6c0001', 'IN_PROGRESS', 'IN PROGRESS'),
    ('5b2e9a4f-7d2f-4dab-8b82-1d2a7f6c0002', 'EVALUATING', 'EVALUATING'),
    ('5b2e9a4f-7d2f-4dab-8b82-1d2a7f6c0003', 'IN_REVIEW', 'IN REVIEW'),
    ('5b2e9a4f-7d2f-4dab-8b82-1d2a7f6c0004', 'APPROVED', 'APPROVED'),
    ('5b2e9a4f-7d2f-4dab-8b82-1d2a7f6c0005', 'REJECTED', 'REJECTED');

INSERT INTO mime_type (id, value, description) VALUES
    ('4c3f0b5a-8e3a-4ebc-9c93-2e3b8a7d0001', 'application/pdf', 'PDF document'),
    ('4c3f0b5a-8e3a-4ebc-9c93-2e3b8a7d0002', 'image/png', 'PNG image'),
    ('4c3f0b5a-8e3a-4ebc-9c93-2e3b8a7d0003', 'image/jpeg', 'JPEG image');
