-- Usage contract aggregate (D2, D34). One row per contractNegotiationId.
CREATE TABLE usage_contract (
    contract_negotiation_id  VARCHAR(128) PRIMARY KEY,
    side                     VARCHAR(16)  NOT NULL,
    contract_agreement_id    VARCHAR(128),
    contract_definition_id   VARCHAR(128),
    contract_offer_id        VARCHAR(128),
    asset_id                 VARCHAR(128),
    provider_id              VARCHAR(128),
    consumer_id              VARCHAR(128),
    resource_name            VARCHAR(256),
    provider_name            VARCHAR(256),
    consumer_name            VARCHAR(256),
    human_readable           TEXT,
    hash                     CHAR(64),
    establishment_status     VARCHAR(16)  NOT NULL,
    lifecycle_status         VARCHAR(16)  NOT NULL,
    process_status           VARCHAR(32)  NOT NULL,
    offer_status             VARCHAR(16),
    consumer_signature_date  TIMESTAMPTZ,
    provider_signature_date  TIMESTAMPTZ,
    expiration_date          TIMESTAMPTZ,
    validation_result        VARCHAR(16),
    rejection_reason         VARCHAR(48),
    validation_detail        VARCHAR(256),
    validated_at             TIMESTAMPTZ,
    last_request_action      VARCHAR(32),
    last_request_reason      VARCHAR(1000),
    last_request_by          VARCHAR(16),
    last_request_date        TIMESTAMPTZ,
    consumer_credential      TEXT,
    provider_credential      TEXT,
    decision_started_at      TIMESTAMPTZ,
    version                  BIGINT       NOT NULL DEFAULT 0,
    created_date             TIMESTAMPTZ  NOT NULL,
    last_updated_date        TIMESTAMPTZ  NOT NULL
);

CREATE INDEX ix_usage_contract_side_agreement ON usage_contract (side, contract_agreement_id);
CREATE INDEX ix_usage_contract_updated ON usage_contract (last_updated_date DESC, contract_negotiation_id);
CREATE INDEX ix_usage_contract_consumer_asset ON usage_contract (consumer_id, asset_id);
CREATE INDEX ix_usage_contract_establishment ON usage_contract (establishment_status, last_updated_date);

-- Inbound lifecycle messages already applied (D22, MSV-04).
CREATE TABLE lifecycle_message (
    message_id               UUID PRIMARY KEY,
    contract_negotiation_id  VARCHAR(128) NOT NULL,
    received_at              TIMESTAMPTZ  NOT NULL
);

-- Contract Clause document metadata (D25); the bytes live in object storage.
CREATE TABLE contract_clause_document (
    document_id    UUID PRIMARY KEY,
    document_name  VARCHAR(256) NOT NULL,
    media_type     VARCHAR(128) NOT NULL,
    hash           CHAR(64)     NOT NULL,
    size_bytes     BIGINT       NOT NULL,
    object_key     VARCHAR(64)  NOT NULL,
    created_date   TIMESTAMPTZ  NOT NULL
);

-- Scheduler lock (ShedLock), so the establishment timeout runs on one replica at a time (D41, Q5).
CREATE TABLE shedlock (
    name        VARCHAR(64)  PRIMARY KEY,
    lock_until  TIMESTAMPTZ  NOT NULL,
    locked_at   TIMESTAMPTZ  NOT NULL,
    locked_by   VARCHAR(255) NOT NULL
);
