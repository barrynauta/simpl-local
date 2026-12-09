-- Onboarding schema (logical data model traced to CDM onboarding-be-6b7b9d1, see docs/architecture.md)

CREATE TABLE participant_type (
    id    UUID PRIMARY KEY,
    value VARCHAR(50)  NOT NULL UNIQUE,
    label VARCHAR(255) NOT NULL
);

INSERT INTO participant_type (id, value, label) VALUES
 ('6f1c2a10-0001-4c3e-9a51-000000000001', 'CONSUMER', 'Consumer'),
 ('6f1c2a10-0001-4c3e-9a51-000000000002', 'DATA_PROVIDER', 'Data Provider'),
 ('6f1c2a10-0001-4c3e-9a51-000000000003', 'INFRASTRUCTURE_PROVIDER', 'Infrastructure Provider'),
 ('6f1c2a10-0001-4c3e-9a51-000000000004', 'APPLICATION_PROVIDER', 'Application Provider');

CREATE TABLE onboarding_status (
    id    UUID PRIMARY KEY,
    value VARCHAR(20)  NOT NULL UNIQUE,
    label VARCHAR(255) NOT NULL
);

-- D28 settled: labels IN PROGRESS, EVALUATING, IN REVIEW, APPROVED, REJECTED; setLabel can change them
INSERT INTO onboarding_status (id, value, label) VALUES
 ('7a2d3b20-0002-4d4f-8b62-000000000001', 'IN_PROGRESS', 'IN PROGRESS'),
 ('7a2d3b20-0002-4d4f-8b62-000000000002', 'EVALUATING', 'EVALUATING'),
 ('7a2d3b20-0002-4d4f-8b62-000000000003', 'IN_REVIEW', 'IN REVIEW'),
 ('7a2d3b20-0002-4d4f-8b62-000000000004', 'APPROVED', 'APPROVED'),
 ('7a2d3b20-0002-4d4f-8b62-000000000005', 'REJECTED', 'REJECTED');

CREATE TABLE mime_type (
    id          UUID PRIMARY KEY,
    value       VARCHAR(255) NOT NULL UNIQUE,
    description VARCHAR(2000),
    created_at  TIMESTAMPTZ NOT NULL,
    updated_at  TIMESTAMPTZ NOT NULL
);

CREATE TABLE onboarding_template (
    id                        UUID PRIMARY KEY,
    participant_type_id       UUID NOT NULL UNIQUE REFERENCES participant_type (id),
    description               VARCHAR(2000),
    application_instructions  TEXT,
    expiration_timeframe      BIGINT NOT NULL,
    expiration_unit           VARCHAR(10) NOT NULL,
    created_at                TIMESTAMPTZ NOT NULL,
    updated_at                TIMESTAMPTZ NOT NULL
);

CREATE TABLE document_template (
    id           UUID PRIMARY KEY,
    template_id  UUID NOT NULL REFERENCES onboarding_template (id) ON DELETE CASCADE,
    name         VARCHAR(255) NOT NULL,
    description  VARCHAR(2000),
    mandatory    BOOLEAN NOT NULL,
    mime_type_id UUID NOT NULL REFERENCES mime_type (id),
    doc_type     VARCHAR(10) NOT NULL,
    position     INT NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL,
    updated_at   TIMESTAMPTZ NOT NULL
);
CREATE INDEX ix_document_template_template ON document_template (template_id);

CREATE TABLE template_identity_attribute (
    template_id UUID NOT NULL REFERENCES onboarding_template (id) ON DELETE CASCADE,
    position    INT NOT NULL,
    code        VARCHAR(255) NOT NULL,
    PRIMARY KEY (template_id, position)
);

CREATE TABLE validation_rule (
    id                   UUID PRIMARY KEY,
    template_id          UUID NOT NULL REFERENCES onboarding_template (id) ON DELETE CASCADE,
    rule_type            VARCHAR(30) NOT NULL,
    name                 VARCHAR(255) NOT NULL,
    definition           TEXT NOT NULL,
    position             INT NOT NULL,
    created_at           TIMESTAMPTZ NOT NULL,
    updated_at           TIMESTAMPTZ NOT NULL
);
CREATE INDEX ix_validation_rule_template ON validation_rule (template_id);

CREATE TABLE onboarding_request (
    id                        UUID PRIMARY KEY,
    applicant_id              VARCHAR(255) NOT NULL,
    applicant_username        VARCHAR(255),
    applicant_first_name      VARCHAR(255),
    applicant_last_name       VARCHAR(255),
    applicant_email           VARCHAR(255),
    applicant_auth_provider   VARCHAR(20),
    organization              VARCHAR(255) NOT NULL,
    contact_email             VARCHAR(255) NOT NULL,
    participant_type_id       UUID NOT NULL REFERENCES participant_type (id),
    template_id               UUID REFERENCES onboarding_template (id),
    application_instructions  TEXT,
    status                    VARCHAR(20) NOT NULL,
    rejection_cause           VARCHAR(255),
    expiration_timeframe      BIGINT NOT NULL,
    expiration_unit           VARCHAR(10) NOT NULL,
    participant_id            UUID,
    credential_id             VARCHAR(255),
    created_at                TIMESTAMPTZ NOT NULL,
    updated_at                TIMESTAMPTZ NOT NULL,
    last_status_update_at     TIMESTAMPTZ NOT NULL,
    version                   BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX ix_request_applicant ON onboarding_request (applicant_id);
CREATE INDEX ix_request_status ON onboarding_request (status);
CREATE INDEX ix_request_template ON onboarding_request (template_id);

CREATE TABLE request_document (
    id                    UUID PRIMARY KEY,
    request_id            UUID NOT NULL REFERENCES onboarding_request (id) ON DELETE CASCADE,
    document_template_id  UUID,
    name                  VARCHAR(255),
    description           VARCHAR(2000),
    mime_type_id          UUID,
    mime_value            VARCHAR(255),
    doc_type              VARCHAR(10) NOT NULL,
    mandatory             BOOLEAN NOT NULL,
    requested_by_notary   BOOLEAN NOT NULL DEFAULT FALSE,
    filename              VARCHAR(255),
    filesize              BIGINT NOT NULL DEFAULT 0,
    content_version       BIGINT NOT NULL DEFAULT 0,
    position              INT NOT NULL,
    created_at            TIMESTAMPTZ NOT NULL,
    updated_at            TIMESTAMPTZ NOT NULL
);
CREATE INDEX ix_request_document_request ON request_document (request_id);
CREATE INDEX ix_request_document_mime ON request_document (mime_type_id);

CREATE TABLE document_content (
    document_id UUID PRIMARY KEY REFERENCES request_document (id) ON DELETE CASCADE,
    content     BYTEA NOT NULL
);

CREATE TABLE request_comment (
    id          UUID PRIMARY KEY,
    request_id  UUID NOT NULL REFERENCES onboarding_request (id) ON DELETE CASCADE,
    author      VARCHAR(255) NOT NULL,
    content     TEXT NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL,
    updated_at  TIMESTAMPTZ NOT NULL
);
CREATE INDEX ix_request_comment_request ON request_comment (request_id);

CREATE TABLE rule_execution (
    id                   UUID PRIMARY KEY,
    request_id           UUID NOT NULL REFERENCES onboarding_request (id) ON DELETE CASCADE,
    document_id          UUID REFERENCES request_document (id) ON DELETE SET NULL,
    rule_id              UUID NOT NULL,
    rule_type            VARCHAR(30) NOT NULL,
    name                 VARCHAR(255) NOT NULL,
    required_rule        BOOLEAN NOT NULL,
    for_approval         BOOLEAN NOT NULL,
    rule_snapshot        TEXT NOT NULL,
    status               VARCHAR(20) NOT NULL,
    remarks              TEXT,
    executed_content_version BIGINT,
    execution_start      TIMESTAMPTZ,
    execution_end        TIMESTAMPTZ,
    position             INT NOT NULL
);
CREATE INDEX ix_rule_execution_request ON rule_execution (request_id);
CREATE INDEX ix_rule_execution_rule ON rule_execution (rule_id);

CREATE TABLE request_identity_attribute (
    request_id UUID NOT NULL REFERENCES onboarding_request (id) ON DELETE CASCADE,
    position   INT NOT NULL,
    code       VARCHAR(255) NOT NULL,
    PRIMARY KEY (request_id, position)
);

CREATE TABLE eidas_document (
    document_id UUID PRIMARY KEY REFERENCES request_document (id) ON DELETE CASCADE,
    attributes  TEXT NOT NULL,
    fetched_at  TIMESTAMPTZ NOT NULL
);

CREATE TABLE account_deletion (
    applicant_id  VARCHAR(255) PRIMARY KEY,
    requested_at  TIMESTAMPTZ NOT NULL
);
