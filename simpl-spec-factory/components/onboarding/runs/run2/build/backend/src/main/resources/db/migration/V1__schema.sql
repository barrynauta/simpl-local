-- Logical/physical data model of the onboarding component. Class names follow the CDM onboarding-be-6b7b9d1
-- (OnboardingRequest, OnboardingTemplate, OnboardingDocumentTemplate, OnboardingDocument, OnboardingComment,
-- ValidationRule, OnboardingValidationRuleExecution); see docs/architecture.md for the trace.

create table mime_type (
    id          uuid primary key,
    value       varchar(255) not null,
    description varchar(255) not null,
    created_at  timestamptz  not null,
    updated_at  timestamptz  not null
);
create unique index ux_mime_type_value on mime_type (lower(value));

create table onboarding_template (
    id                       uuid primary key,
    participant_type         varchar(40)  not null,
    description              varchar(255),
    expiration_timeframe     integer      not null,
    expiration_unit          varchar(10)  not null,
    application_instructions varchar(2000),
    created_at               timestamptz  not null,
    updated_at               timestamptz  not null
);
create unique index ux_template_participant_type on onboarding_template (participant_type);

create table document_template (
    id           uuid primary key,
    template_id  uuid         not null references onboarding_template (id) on delete cascade,
    name         varchar(50)  not null,
    description  varchar(255),
    mandatory    boolean      not null,
    mime_type_id uuid         not null references mime_type (id),
    type         varchar(10)  not null,
    position     integer      not null,
    created_at   timestamptz  not null,
    updated_at   timestamptz  not null
);
create index ix_document_template_template on document_template (template_id);

create table template_identity_attribute (
    template_id uuid         not null references onboarding_template (id) on delete cascade,
    position    integer      not null,
    code        varchar(255) not null,
    primary key (template_id, position)
);

create table validation_rule (
    id                   uuid primary key,
    template_id          uuid         not null references onboarding_template (id) on delete cascade,
    parent_id            uuid references validation_rule (id) on delete cascade,
    position             integer      not null,
    rule_type            varchar(30)  not null,
    name                 varchar(255) not null,
    description          varchar(500),
    valid_since          timestamptz  not null,
    valid_to             timestamptz,
    active               boolean,
    for_approval         boolean,
    required             boolean,
    document_template_id uuid references document_template (id),
    validation_uri       varchar(2048),
    strategy             varchar(20),
    eidas_person_type    varchar(20),
    eidas_attribute_id   uuid,
    eidas_condition      varchar(20),
    eidas_value          text,
    created_at           timestamptz  not null,
    updated_at           timestamptz  not null
);
create index ix_rule_template on validation_rule (template_id);
create index ix_rule_parent on validation_rule (parent_id);

create table onboarding_request (
    id                    uuid primary key,
    owner_sub             varchar(255) not null,
    applicant_username    varchar(255),
    applicant_first_name  varchar(255),
    applicant_last_name   varchar(255),
    applicant_email       varchar(255),
    auth_provider         varchar(20),
    participant_type      varchar(40)  not null,
    template_id           uuid         not null references onboarding_template (id),
    organization          varchar(255) not null,
    organization_key      varchar(255) not null,
    contact_email         varchar(255) not null,
    status                varchar(20)  not null,
    rejection_cause       varchar(255),
    expiration_timeframe  integer      not null,
    expiration_unit       varchar(10)  not null,
    participant_id        uuid,
    credential_id         varchar(255),
    submit_count          integer      not null default 0,
    evaluation_started_at timestamptz,
    created_at            timestamptz  not null,
    updated_at            timestamptz  not null,
    last_status_update_at timestamptz  not null,
    version               bigint       not null default 0
);
create unique index ux_request_owner_org on onboarding_request (owner_sub, organization_key);
create index ix_request_owner on onboarding_request (owner_sub);
create index ix_request_status on onboarding_request (status, last_status_update_at);
create index ix_request_created on onboarding_request (created_at);
create index ix_request_template on onboarding_request (template_id);

create table request_identity_attribute (
    request_id uuid         not null references onboarding_request (id) on delete cascade,
    position   integer      not null,
    code       varchar(255) not null,
    primary key (request_id, position)
);

create table onboarding_document (
    id                   uuid primary key,
    request_id           uuid         not null references onboarding_request (id) on delete cascade,
    position             integer      not null,
    document_template_id uuid,
    dt_name              varchar(50),
    dt_description       varchar(255),
    dt_created_at        timestamptz,
    dt_updated_at        timestamptz,
    description          varchar(255),
    mime_type_id         uuid         not null references mime_type (id),
    mandatory            boolean      not null,
    type                 varchar(10)  not null,
    requested_by_notary  boolean      not null default false,
    filename             varchar(255),
    filesize             bigint,
    eidas_verified       boolean,
    created_at           timestamptz  not null,
    updated_at           timestamptz  not null
);
create index ix_document_request on onboarding_document (request_id);
create index ix_document_mime on onboarding_document (mime_type_id);

-- Document content is kept apart so lists never load it (E3: content in the database, bytea).
create table document_content (
    document_id uuid primary key references onboarding_document (id) on delete cascade,
    content     bytea not null
);

create table onboarding_comment (
    id         uuid primary key,
    request_id uuid          not null references onboarding_request (id) on delete cascade,
    author     varchar(255),
    content    varchar(5000) not null,
    created_at timestamptz   not null,
    updated_at timestamptz   not null
);
create index ix_comment_request on onboarding_comment (request_id);

-- Snapshot of a validation rule in a request (D8) plus its current execution (OnboardingValidationRuleExecution).
create table rule_execution (
    id                 uuid primary key,
    request_id         uuid        not null references onboarding_request (id) on delete cascade,
    source_rule_id     uuid        not null,
    anchor_document_id uuid,
    document_ids       varchar(2000),
    position           integer     not null,
    definition         text        not null,
    required           boolean     not null,
    for_approval       boolean     not null,
    status             varchar(20) not null,
    remarks            text,
    execution_start    timestamptz,
    execution_end      timestamptz,
    run_token          uuid
);
create index ix_execution_request on rule_execution (request_id);
create index ix_execution_source_rule on rule_execution (source_rule_id);

-- Mail outbox (D71)
create table mail_outbox (
    id              uuid primary key,
    recipient       varchar(255),
    recipient_role  varchar(30),
    subject         varchar(1000) not null,
    body            text          not null,
    status          varchar(10)   not null,
    attempts        integer       not null default 0,
    next_attempt_at timestamptz   not null,
    created_at      timestamptz   not null,
    last_error      varchar(1000)
);
create index ix_outbox_pending on mail_outbox (status, next_attempt_at);

-- DELETE /user marks (D13)
create table account_deletion (
    user_sub     varchar(255) primary key,
    requested_at timestamptz  not null
);

-- ShedLock: one replica runs each job run (E7, Q5)
create table shedlock (
    name       varchar(64)  primary key,
    lock_until timestamptz  not null,
    locked_at  timestamptz  not null,
    locked_by  varchar(255) not null
);

-- Seed: the three MIME types with a content signature check (D11).
insert into mime_type (id, value, description, created_at, updated_at) values
 ('6f1c0a2e-0d5b-4c1e-9a51-000000000001', 'application/pdf', 'PDF document', now(), now()),
 ('6f1c0a2e-0d5b-4c1e-9a51-000000000002', 'image/png', 'PNG image', now(), now()),
 ('6f1c0a2e-0d5b-4c1e-9a51-000000000003', 'image/jpeg', 'JPEG image', now(), now());
