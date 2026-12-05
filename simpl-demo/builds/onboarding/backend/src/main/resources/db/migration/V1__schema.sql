-- Onboarding store (E3). Document content lives in the database (bytea).

CREATE TABLE mime_type (
    id          uuid PRIMARY KEY,
    value       varchar(255) NOT NULL,
    value_key   varchar(255) NOT NULL,
    description varchar(255) NOT NULL DEFAULT '',
    created_at  timestamptz NOT NULL,
    updated_at  timestamptz NOT NULL
);
CREATE UNIQUE INDEX mime_type_value_key ON mime_type (value_key);

CREATE TABLE onboarding_template (
    id                       uuid PRIMARY KEY,
    participant_type         varchar(40) NOT NULL,
    description              varchar(255),
    expiration_timeframe     integer NOT NULL,
    expiration_unit          varchar(10) NOT NULL,
    application_instructions varchar(2000),
    created_at               timestamptz NOT NULL,
    updated_at               timestamptz NOT NULL
);
CREATE UNIQUE INDEX onboarding_template_type ON onboarding_template (participant_type);

CREATE TABLE document_template (
    id           uuid PRIMARY KEY,
    template_id  uuid NOT NULL REFERENCES onboarding_template (id) ON DELETE CASCADE,
    position     integer NOT NULL,
    name         varchar(50) NOT NULL,
    description  varchar(255) NOT NULL,
    mandatory    boolean NOT NULL,
    mime_type_id uuid NOT NULL REFERENCES mime_type (id),
    doc_type     varchar(10) NOT NULL,
    created_at   timestamptz NOT NULL,
    updated_at   timestamptz NOT NULL
);
CREATE INDEX document_template_template ON document_template (template_id);

CREATE TABLE template_identity_attribute (
    template_id uuid NOT NULL REFERENCES onboarding_template (id) ON DELETE CASCADE,
    position    integer NOT NULL,
    code        varchar(255) NOT NULL,
    PRIMARY KEY (template_id, position)
);

CREATE TABLE validation_rule (
    id                   uuid PRIMARY KEY,
    template_id          uuid NOT NULL REFERENCES onboarding_template (id) ON DELETE CASCADE,
    parent_id            uuid REFERENCES validation_rule (id) ON DELETE CASCADE,
    position             integer NOT NULL,
    rule_type            varchar(30) NOT NULL,
    name                 varchar(255) NOT NULL,
    description          varchar(500),
    valid_since          timestamptz,
    valid_to             timestamptz,
    active               boolean NOT NULL,
    for_approval         boolean NOT NULL,
    required             boolean NOT NULL,
    document_template_id uuid REFERENCES document_template (id),
    validation_uri       varchar(2048),
    strategy             varchar(20),
    eidas_person_type    varchar(20),
    eidas_attribute_id   uuid,
    eidas_condition      varchar(20),
    eidas_value          varchar(1000),
    created_at           timestamptz NOT NULL,
    updated_at           timestamptz NOT NULL
);
CREATE INDEX validation_rule_template ON validation_rule (template_id);
CREATE INDEX validation_rule_parent ON validation_rule (parent_id);

CREATE TABLE onboarding_request (
    id                     uuid PRIMARY KEY,
    owner_sub              varchar(255) NOT NULL,
    owner_username         varchar(255),
    owner_first_name       varchar(255),
    owner_last_name        varchar(255),
    owner_email            varchar(255),
    organization           varchar(255) NOT NULL,
    organization_key       varchar(255) NOT NULL,
    contact_email          varchar(255) NOT NULL,
    participant_type       varchar(40) NOT NULL,
    template_id            uuid REFERENCES onboarding_template (id),
    status                 varchar(20) NOT NULL,
    rejection_cause        varchar(255),
    expiration_timeframe   integer NOT NULL,
    expiration_unit        varchar(10) NOT NULL,
    credential_id          varchar(255),
    participant_id         uuid,
    submit_count           integer NOT NULL DEFAULT 0,
    created_at             timestamptz NOT NULL,
    updated_at             timestamptz NOT NULL,
    last_status_update_at  timestamptz NOT NULL,
    version                bigint NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX onboarding_request_owner_org ON onboarding_request (owner_sub, organization_key);
CREATE INDEX onboarding_request_status ON onboarding_request (status, last_status_update_at);
CREATE INDEX onboarding_request_created ON onboarding_request (created_at, id);
CREATE INDEX onboarding_request_template ON onboarding_request (template_id);

CREATE TABLE request_document (
    id                   uuid PRIMARY KEY,
    request_id           uuid NOT NULL REFERENCES onboarding_request (id) ON DELETE CASCADE,
    position             integer NOT NULL,
    document_template_id uuid,
    template_name        varchar(50),
    template_description varchar(255),
    template_created_at  timestamptz,
    template_updated_at  timestamptz,
    description          varchar(255),
    mandatory            boolean NOT NULL,
    mime_type_id         uuid NOT NULL,
    mime_value           varchar(255) NOT NULL,
    mime_description     varchar(255),
    doc_type             varchar(10) NOT NULL,
    requested_by_notary  boolean NOT NULL DEFAULT false,
    filename             varchar(255),
    filesize             bigint NOT NULL DEFAULT 0,
    content              bytea,
    content_hash         varchar(64),
    signature_verified   boolean,
    created_at           timestamptz NOT NULL,
    updated_at           timestamptz NOT NULL
);
CREATE INDEX request_document_request ON request_document (request_id);

CREATE TABLE request_comment (
    id         uuid PRIMARY KEY,
    request_id uuid NOT NULL REFERENCES onboarding_request (id) ON DELETE CASCADE,
    author     varchar(255) NOT NULL,
    content    varchar(5000) NOT NULL,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL
);
CREATE INDEX request_comment_request ON request_comment (request_id, created_at);

CREATE TABLE request_identity_attribute (
    request_id uuid NOT NULL REFERENCES onboarding_request (id) ON DELETE CASCADE,
    position   integer NOT NULL,
    code       varchar(255) NOT NULL,
    PRIMARY KEY (request_id, position)
);

-- Rule snapshot taken at request creation (D8).
CREATE TABLE request_rule (
    id                  uuid PRIMARY KEY,
    request_id          uuid NOT NULL REFERENCES onboarding_request (id) ON DELETE CASCADE,
    source_rule_id      uuid NOT NULL,
    root_id             uuid NOT NULL,
    parent_id           uuid,
    position            integer NOT NULL,
    rule_type           varchar(30) NOT NULL,
    name                varchar(255) NOT NULL,
    description         varchar(500),
    required            boolean NOT NULL,
    for_approval        boolean NOT NULL,
    document_id         uuid,
    validation_uri      varchar(2048),
    strategy            varchar(20),
    eidas_person_type   varchar(20),
    eidas_attribute_uri varchar(500),
    eidas_condition     varchar(20),
    eidas_value         varchar(1000)
);
CREATE INDEX request_rule_request ON request_rule (request_id);
CREATE INDEX request_rule_source ON request_rule (source_rule_id);

-- One execution per top-level snapshot rule.
CREATE TABLE rule_execution (
    id                uuid PRIMARY KEY,
    request_id        uuid NOT NULL REFERENCES onboarding_request (id) ON DELETE CASCADE,
    request_rule_id   uuid NOT NULL UNIQUE REFERENCES request_rule (id) ON DELETE CASCADE,
    status            varchar(20) NOT NULL,
    remarks           text,
    execution_start   timestamptz,
    execution_end     timestamptz,
    input_fingerprint varchar(64),
    attempt           uuid
);
CREATE INDEX rule_execution_request ON rule_execution (request_id);

-- Mail outbox (D71).
CREATE TABLE mail_outbox (
    id              uuid PRIMARY KEY,
    recipient       varchar(255) NOT NULL,
    first_name      varchar(255),
    subject         varchar(1000) NOT NULL,
    body            text NOT NULL,
    status          varchar(10) NOT NULL,
    attempts        integer NOT NULL DEFAULT 0,
    next_attempt_at timestamptz NOT NULL,
    created_at      timestamptz NOT NULL
);
CREATE INDEX mail_outbox_due ON mail_outbox (status, next_attempt_at);

-- Accounts marked for deletion by DELETE /tier1/v2/user (D13).
CREATE TABLE account_deletion (
    sub          varchar(255) PRIMARY KEY,
    requested_at timestamptz NOT NULL
);

CREATE TABLE shedlock (
    name       varchar(64) PRIMARY KEY,
    lock_until timestamptz NOT NULL,
    locked_at  timestamptz NOT NULL,
    locked_by  varchar(255) NOT NULL
);
