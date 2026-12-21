-- Contract Manager store (E4, MSV-02). Traces to CDM:contract-manager-be:ContractAgreement (to be renamed UsageContract, D34).
CREATE TABLE usage_contract (
    contract_negotiation_id   VARCHAR(128) PRIMARY KEY,
    side                      VARCHAR(10)  NOT NULL,
    contract_agreement_id     VARCHAR(36)  UNIQUE,
    contract_definition_id    VARCHAR(128),
    contract_offer_id         VARCHAR(128),
    asset_id                  VARCHAR(128),
    provider_id               VARCHAR(256),
    consumer_id               VARCHAR(256),
    resource_name             VARCHAR(256),
    provider_name             VARCHAR(256),
    consumer_name             VARCHAR(256),
    human_readable            TEXT,
    offer_hash                VARCHAR(64),
    establishment_status      VARCHAR(16)  NOT NULL,
    lifecycle_status          VARCHAR(16)  NOT NULL,
    process_status            VARCHAR(32)  NOT NULL,
    offer_status              VARCHAR(16),
    expiration_date           TIMESTAMPTZ,
    consumer_signature_date   TIMESTAMPTZ,
    provider_signature_date   TIMESTAMPTZ,
    validation_result         VARCHAR(16),
    rejection_reason          VARCHAR(64),
    validation_detail         VARCHAR(512),
    validated_at              TIMESTAMPTZ,
    last_request_action       VARCHAR(32),
    last_request_reason       VARCHAR(1000),
    last_request_by           VARCHAR(16),
    last_request_date         TIMESTAMPTZ,
    consumer_vc               TEXT,
    provider_vc               TEXT,
    received_vc               TEXT,
    decision_started_at       TIMESTAMPTZ,
    version                   BIGINT       NOT NULL DEFAULT 0,
    created_date              TIMESTAMPTZ  NOT NULL,
    last_updated_date         TIMESTAMPTZ  NOT NULL
);
CREATE INDEX usage_contract_consumer_asset ON usage_contract (consumer_id, asset_id);
CREATE INDEX usage_contract_updated ON usage_contract (last_updated_date DESC, contract_negotiation_id);
CREATE INDEX usage_contract_establishment ON usage_contract (establishment_status, last_updated_date);

CREATE TABLE task (
    id                       BIGSERIAL PRIMARY KEY,
    type                     VARCHAR(32)  NOT NULL,
    contract_negotiation_id  VARCHAR(128) NOT NULL,
    payload                  TEXT,
    attempts                 INT          NOT NULL DEFAULT 0,
    next_attempt_at          TIMESTAMPTZ  NOT NULL,
    claimed_until            TIMESTAMPTZ,
    correlation_id           VARCHAR(64),
    created_at               TIMESTAMPTZ  NOT NULL
);
CREATE INDEX task_due ON task (next_attempt_at);

CREATE TABLE processed_message (
    message_id               UUID PRIMARY KEY,
    contract_negotiation_id  VARCHAR(128) NOT NULL,
    received_at              TIMESTAMPTZ  NOT NULL
);

CREATE TABLE contract_clause_document (
    document_id    UUID PRIMARY KEY,
    document_name  VARCHAR(255) NOT NULL,
    media_type     VARCHAR(128) NOT NULL,
    hash           VARCHAR(64)  NOT NULL,
    size_bytes     BIGINT       NOT NULL,
    object_key     VARCHAR(64)  NOT NULL,
    created_date   TIMESTAMPTZ  NOT NULL
);

CREATE TABLE shedlock (
    name        VARCHAR(64)  PRIMARY KEY,
    lock_until  TIMESTAMPTZ  NOT NULL,
    locked_at   TIMESTAMPTZ  NOT NULL,
    locked_by   VARCHAR(255) NOT NULL
);
