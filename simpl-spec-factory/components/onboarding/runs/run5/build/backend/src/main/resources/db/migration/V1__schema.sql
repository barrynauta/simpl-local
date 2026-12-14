CREATE TABLE participant_type (
    id          UUID PRIMARY KEY,
    value       VARCHAR(64)  NOT NULL UNIQUE,
    label       VARCHAR(255) NOT NULL,
    position    INT          NOT NULL
);

CREATE TABLE onboarding_status (
    id          UUID PRIMARY KEY,
    value       VARCHAR(32)  NOT NULL UNIQUE,
    label       VARCHAR(255) NOT NULL,
    position    INT          NOT NULL
);

CREATE TABLE mime_type (
    id                 UUID PRIMARY KEY,
    value              VARCHAR(255) NOT NULL UNIQUE,
    description        VARCHAR(255),
    creation_timestamp TIMESTAMPTZ  NOT NULL,
    update_timestamp   TIMESTAMPTZ  NOT NULL
);

CREATE TABLE onboarding_template (
    id                             UUID PRIMARY KEY,
    participant_type               VARCHAR(64)  NOT NULL UNIQUE,
    description                    VARCHAR(255),
    expiration_timeframe           BIGINT       NOT NULL,
    expiration_timeframe_time_unit VARCHAR(16)  NOT NULL,
    application_instructions       TEXT,
    creation_timestamp             TIMESTAMPTZ  NOT NULL,
    update_timestamp               TIMESTAMPTZ  NOT NULL,
    version                        BIGINT       NOT NULL DEFAULT 0
);

CREATE TABLE template_identity_attribute (
    template_id UUID         NOT NULL REFERENCES onboarding_template (id) ON DELETE CASCADE,
    position    INT          NOT NULL,
    code        VARCHAR(255) NOT NULL,
    PRIMARY KEY (template_id, position)
);

CREATE TABLE document_template (
    id                 UUID PRIMARY KEY,
    template_id        UUID         NOT NULL REFERENCES onboarding_template (id) ON DELETE CASCADE,
    position           INT          NOT NULL,
    name               VARCHAR(255) NOT NULL,
    description        VARCHAR(255),
    mandatory          BOOLEAN      NOT NULL,
    mime_type_id       UUID         REFERENCES mime_type (id),
    type               VARCHAR(16)  NOT NULL,
    creation_timestamp TIMESTAMPTZ  NOT NULL,
    update_timestamp   TIMESTAMPTZ  NOT NULL
);
CREATE INDEX idx_document_template_template ON document_template (template_id);

CREATE TABLE validation_rule (
    id                        UUID PRIMARY KEY,
    template_id               UUID         NOT NULL REFERENCES onboarding_template (id) ON DELETE CASCADE,
    parent_id                 UUID         REFERENCES validation_rule (id) ON DELETE CASCADE,
    position                  INT          NOT NULL,
    rule_type                 VARCHAR(32)  NOT NULL,
    name                      VARCHAR(255) NOT NULL,
    description               VARCHAR(500),
    valid_since               TIMESTAMPTZ  NOT NULL,
    valid_to                  TIMESTAMPTZ,
    active                    BOOLEAN      NOT NULL,
    for_approval              BOOLEAN      NOT NULL,
    required                  BOOLEAN      NOT NULL,
    document_template_id      UUID         REFERENCES document_template (id),
    validation_uri            VARCHAR(2048),
    strategy                  VARCHAR(16),
    eidas_person_type         VARCHAR(32),
    eidas_attribute_id        UUID,
    eidas_attribute_condition VARCHAR(16),
    eidas_attribute_value     VARCHAR(1024),
    creation_timestamp        TIMESTAMPTZ  NOT NULL,
    update_timestamp          TIMESTAMPTZ  NOT NULL
);
CREATE INDEX idx_validation_rule_template ON validation_rule (template_id);
CREATE INDEX idx_validation_rule_parent ON validation_rule (parent_id);

CREATE TABLE onboarding_request (
    id                             UUID PRIMARY KEY,
    version                        BIGINT       NOT NULL DEFAULT 0,
    status                         VARCHAR(32)  NOT NULL,
    applicant_id                   VARCHAR(255) NOT NULL,
    applicant_username             VARCHAR(255),
    applicant_first_name           VARCHAR(255),
    applicant_last_name            VARCHAR(255),
    applicant_email                VARCHAR(255),
    participant_type               VARCHAR(64)  NOT NULL,
    template_id                    UUID         NOT NULL REFERENCES onboarding_template (id),
    application_instructions       TEXT,
    organization                   VARCHAR(255) NOT NULL,
    contact_email                  VARCHAR(255) NOT NULL,
    rejection_cause                VARCHAR(255),
    expiration_timeframe           BIGINT       NOT NULL,
    expiration_timeframe_time_unit VARCHAR(16)  NOT NULL,
    participant_id                 UUID,
    credential_id                  VARCHAR(255),
    creation_timestamp             TIMESTAMPTZ  NOT NULL,
    update_timestamp               TIMESTAMPTZ  NOT NULL,
    last_status_update_timestamp   TIMESTAMPTZ  NOT NULL
);
CREATE INDEX idx_request_applicant ON onboarding_request (applicant_id);
CREATE INDEX idx_request_status ON onboarding_request (status);
CREATE INDEX idx_request_template ON onboarding_request (template_id);

CREATE TABLE request_identity_attribute (
    request_id UUID         NOT NULL REFERENCES onboarding_request (id) ON DELETE CASCADE,
    position   INT          NOT NULL,
    code       VARCHAR(255) NOT NULL,
    PRIMARY KEY (request_id, position)
);

CREATE TABLE request_document (
    id                     UUID PRIMARY KEY,
    request_id             UUID         NOT NULL REFERENCES onboarding_request (id) ON DELETE CASCADE,
    position               INT          NOT NULL,
    document_template_id   UUID,
    template_name          VARCHAR(255),
    template_description   VARCHAR(255),
    template_mandatory     BOOLEAN,
    template_type          VARCHAR(16),
    description            VARCHAR(255),
    mandatory              BOOLEAN      NOT NULL,
    mime_type_id           UUID,
    mime_type_value        VARCHAR(255),
    mime_type_description  VARCHAR(255),
    type                   VARCHAR(16)  NOT NULL,
    requested_by_notary    BOOLEAN      NOT NULL,
    filename               VARCHAR(255),
    filesize               BIGINT,
    content                BYTEA,
    content_version        BIGINT       NOT NULL DEFAULT 0,
    creation_timestamp     TIMESTAMPTZ  NOT NULL,
    update_timestamp       TIMESTAMPTZ  NOT NULL
);
CREATE INDEX idx_request_document_request ON request_document (request_id);

CREATE TABLE request_comment (
    id                 UUID PRIMARY KEY,
    request_id         UUID          NOT NULL REFERENCES onboarding_request (id) ON DELETE CASCADE,
    author             VARCHAR(255)  NOT NULL,
    content            VARCHAR(5000) NOT NULL,
    creation_timestamp TIMESTAMPTZ   NOT NULL,
    update_timestamp   TIMESTAMPTZ   NOT NULL
);
CREATE INDEX idx_request_comment_request ON request_comment (request_id);

CREATE TABLE rule_snapshot (
    id                   UUID PRIMARY KEY,
    request_id           UUID         NOT NULL REFERENCES onboarding_request (id) ON DELETE CASCADE,
    position             INT          NOT NULL,
    source_rule_id       UUID         NOT NULL,
    rule_type            VARCHAR(32)  NOT NULL,
    name                 VARCHAR(255) NOT NULL,
    description          VARCHAR(500),
    required             BOOLEAN      NOT NULL,
    for_approval         BOOLEAN      NOT NULL,
    document_id          UUID,
    referenced_documents TEXT         NOT NULL,
    definition           TEXT         NOT NULL
);
CREATE INDEX idx_rule_snapshot_request ON rule_snapshot (request_id);
CREATE INDEX idx_rule_snapshot_source ON rule_snapshot (source_rule_id);

CREATE TABLE rule_execution (
    id              UUID PRIMARY KEY,
    request_id      UUID        NOT NULL REFERENCES onboarding_request (id) ON DELETE CASCADE,
    snapshot_id     UUID        NOT NULL REFERENCES rule_snapshot (id) ON DELETE CASCADE,
    status          VARCHAR(32) NOT NULL,
    remarks         TEXT,
    execution_start TIMESTAMPTZ,
    execution_end   TIMESTAMPTZ,
    version         BIGINT      NOT NULL DEFAULT 0
);
CREATE INDEX idx_rule_execution_request ON rule_execution (request_id);

CREATE TABLE account_deletion (
    applicant_id   VARCHAR(255) PRIMARY KEY,
    requested_at   TIMESTAMPTZ  NOT NULL,
    username       VARCHAR(255)
);

CREATE TABLE shedlock (
    name       VARCHAR(64)  NOT NULL PRIMARY KEY,
    lock_until TIMESTAMPTZ  NOT NULL,
    locked_at  TIMESTAMPTZ  NOT NULL,
    locked_by  VARCHAR(255) NOT NULL
);
