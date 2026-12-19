-- Usage contract aggregate (D2, D5, D34) and its parts; one row per contractNegotiationId.
create table usage_contract (
    contract_negotiation_id varchar(128) primary key,
    side                    varchar(16)  not null,
    contract_agreement_id   uuid,
    contract_definition_id  varchar(128),
    contract_offer_id       varchar(128),
    asset_id                varchar(128),
    provider_id             varchar(256),
    consumer_id             varchar(256),
    resource_name           varchar(256),
    provider_name           varchar(256),
    consumer_name           varchar(256),
    human_readable          text,
    offer_hash              varchar(64),
    establishment_status    varchar(16)  not null,
    lifecycle_status        varchar(16)  not null,
    process_status          varchar(32)  not null,
    offer_status            varchar(16),
    expiration_date         timestamptz,
    consumer_signature_date timestamptz,
    provider_signature_date timestamptz,
    validation_result       varchar(16),
    rejection_reason        varchar(64),
    validation_detail       varchar(512),
    validated_at            timestamptz,
    last_request_action     varchar(32),
    last_request_reason     varchar(1000),
    last_request_by         varchar(16),
    last_request_date       timestamptz,
    consumer_credential     text,
    provider_credential     text,
    decision_started_at     timestamptz,
    version                 bigint       not null default 0,
    created_date            timestamptz  not null,
    last_updated_date       timestamptz  not null
);
-- One instance may hold both sides of one agreement (D2), so the agreement is unique per side.
create unique index usage_contract_side_agreement on usage_contract (side, contract_agreement_id);
create index usage_contract_agreement on usage_contract (contract_agreement_id);
create index usage_contract_consumer_asset on usage_contract (consumer_id, asset_id);
create index usage_contract_last_updated on usage_contract (last_updated_date desc);
create index usage_contract_establishment on usage_contract (establishment_status, last_updated_date);

-- Inbound lifecycle messages already applied (D22, MSV-04).
create table lifecycle_message (
    message_id              uuid primary key,
    contract_negotiation_id varchar(128) not null,
    received_at             timestamptz  not null
);

-- Work after a commit: connector notifications, validation, Provider signing, email (D13, D16, D20, D41).
create table background_task (
    id                      bigserial primary key,
    kind                    varchar(32)  not null,
    contract_negotiation_id varchar(128) not null,
    payload                 text,
    correlation_id          varchar(64),
    attempts                int          not null default 0,
    status                  varchar(16)  not null default 'PENDING',
    next_attempt_at         timestamptz  not null,
    created_at              timestamptz  not null
);
create index background_task_due on background_task (status, next_attempt_at, id);

-- Contract Clause document metadata (D25); the bytes live in object storage.
create table contract_clause_document (
    document_id   uuid primary key,
    document_name varchar(256) not null,
    media_type    varchar(128) not null,
    hash          varchar(64)  not null,
    size_bytes    bigint       not null,
    object_key    varchar(64)  not null,
    created_date  timestamptz  not null
);
