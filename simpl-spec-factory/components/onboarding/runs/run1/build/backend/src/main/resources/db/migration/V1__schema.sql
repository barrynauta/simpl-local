-- Physical data model of the Onboarding component (decision E3: PostgreSQL 16, document content in the database).
-- Class names follow the CDM onboarding-be-6b7b9d1 (see docs/architecture.md, logical data model).

create table mime_type (
    id           uuid primary key,
    value        varchar(255) not null,
    description  varchar(255) not null,
    created_at   timestamptz  not null,
    updated_at   timestamptz  not null
);
create index ix_mime_type_value on mime_type (value);

create table onboarding_template (
    id                        uuid primary key,
    participant_type          varchar(40)   not null,
    description               varchar(255)  not null,
    application_instructions  varchar(2000),
    expiration_timeframe      integer       not null check (expiration_timeframe between 1 and 1000),
    expiration_unit           varchar(10)   not null,
    created_at                timestamptz   not null,
    updated_at                timestamptz   not null,
    version                   bigint        not null default 0
);
create unique index ux_template_participant_type on onboarding_template (participant_type);

create table document_template (
    id            uuid primary key,
    template_id   uuid          not null references onboarding_template (id) on delete cascade,
    name          varchar(255)  not null,
    description   varchar(255)  not null,
    mandatory     boolean       not null,
    mime_type_id  uuid          not null references mime_type (id),
    type          varchar(10)   not null,
    position      integer       not null,
    created_at    timestamptz   not null,
    updated_at    timestamptz   not null
);
create index ix_document_template_template on document_template (template_id);
create index ix_document_template_mime on document_template (mime_type_id);

create table template_identity_attribute (
    template_id  uuid          not null references onboarding_template (id) on delete cascade,
    position     integer       not null,
    code         varchar(255)  not null,
    primary key (template_id, position)
);

create table validation_rule (
    id             uuid primary key,
    template_id    uuid          not null references onboarding_template (id) on delete cascade,
    rule_type      varchar(40)   not null,
    name           varchar(255)  not null,
    description    varchar(500)  not null,
    valid_since    timestamptz   not null,
    valid_to       timestamptz,
    active         boolean       not null,
    for_approval   boolean       not null,
    required       boolean       not null,
    definition     text          not null,
    created_at     timestamptz   not null,
    updated_at     timestamptz   not null
);
create index ix_validation_rule_template on validation_rule (template_id);

create table onboarding_request (
    id                        uuid primary key,
    owner_sub                 varchar(255)  not null,
    applicant_username        varchar(255),
    applicant_first_name      varchar(255),
    applicant_last_name       varchar(255),
    applicant_email           varchar(255),
    auth_provider             varchar(20)   not null,
    organization              varchar(255)  not null,
    organization_key          varchar(255)  not null,
    contact_email             varchar(255)  not null,
    participant_type          varchar(40)   not null,
    template_id               uuid references onboarding_template (id),
    status                    varchar(20)   not null,
    rejection_cause           varchar(255),
    expiration_timeframe      integer       not null,
    expiration_unit           varchar(10)   not null,
    participant_id            uuid,
    credential_id             varchar(255),
    submit_count              integer       not null default 0,
    created_at                timestamptz   not null,
    updated_at                timestamptz   not null,
    last_status_update_at     timestamptz   not null,
    evaluation_started_at     timestamptz,
    version                   bigint        not null default 0
);
create unique index ux_request_owner_organization on onboarding_request (owner_sub, organization_key);
create index ix_request_owner on onboarding_request (owner_sub);
create index ix_request_status_last_change on onboarding_request (status, last_status_update_at);
create index ix_request_template on onboarding_request (template_id);
create index ix_request_created on onboarding_request (created_at);

create table request_identity_attribute (
    request_id  uuid          not null references onboarding_request (id) on delete cascade,
    position    integer       not null,
    code        varchar(255)  not null,
    primary key (request_id, position)
);

create table onboarding_document (
    id                     uuid primary key,
    request_id             uuid          not null references onboarding_request (id) on delete cascade,
    document_template_id   uuid,
    name                   varchar(255),
    description            varchar(255),
    mandatory              boolean       not null,
    mime_type_id           uuid,
    mime_type_value        varchar(255),
    mime_type_description  varchar(255),
    type                   varchar(10)   not null,
    filename               varchar(255),
    filesize               bigint        not null default 0,
    position               integer       not null,
    created_at             timestamptz   not null,
    updated_at             timestamptz   not null
);
create index ix_document_request on onboarding_document (request_id);

create table document_content (
    document_id  uuid primary key references onboarding_document (id) on delete cascade,
    content      bytea not null
);

create table onboarding_comment (
    id          uuid primary key,
    request_id  uuid           not null references onboarding_request (id) on delete cascade,
    author      varchar(255),
    content     varchar(5000)  not null,
    created_at  timestamptz    not null,
    updated_at  timestamptz    not null
);
create index ix_comment_request on onboarding_comment (request_id);

create table rule_execution (
    id               uuid primary key,
    request_id       uuid          not null references onboarding_request (id) on delete cascade,
    document_id      uuid,
    source_rule_id   uuid,
    rule_type        varchar(40)   not null,
    name             varchar(255)  not null,
    description      varchar(500),
    required         boolean       not null,
    for_approval     boolean       not null,
    definition       text          not null,
    status           varchar(20)   not null,
    remarks          text,
    execution_start  timestamptz,
    execution_end    timestamptz,
    position         integer       not null
);
create index ix_execution_request on rule_execution (request_id);
create index ix_execution_source_rule on rule_execution (source_rule_id);

create table account_deletion (
    sub           varchar(255) primary key,
    username      varchar(255),
    requested_at  timestamptz not null
);

-- Seed: the managed mime types a fresh data space starts with (decision D24: owned by this component).
insert into mime_type (id, value, description, created_at, updated_at) values
    ('0b6e2d9a-0000-4000-8000-000000000001', 'application/pdf', 'PDF document', now(), now()),
    ('0b6e2d9a-0000-4000-8000-000000000002', 'image/png', 'PNG image', now(), now()),
    ('0b6e2d9a-0000-4000-8000-000000000003', 'image/jpeg', 'JPEG image', now(), now()),
    ('0b6e2d9a-0000-4000-8000-000000000004', 'application/json', 'JSON document', now(), now());
