-- Contract Manager store (E4, MSV-02). Logical model traced to CDM:contract-manager-be:ContractAgreement (D34).
CREATE TABLE usage_contract (
    contract_negotiation_id VARCHAR(128) PRIMARY KEY,
    side                    VARCHAR(16)  NOT NULL,
    contract_agreement_id   VARCHAR(36),
    contract_definition_id  VARCHAR(128),
    contract_offer_id       VARCHAR(128),
    asset_id                VARCHAR(128),
    provider_id             VARCHAR(128),
    consumer_id             VARCHAR(128),
    resource_name           VARCHAR(256),
    provider_name           VARCHAR(256),
    consumer_name           VARCHAR(256),
    human_readable          TEXT,
    offer_hash              VARCHAR(64),
    establishment_status    VARCHAR(16)  NOT NULL,
    lifecycle_status        VARCHAR(16)  NOT NULL,
    process_status          VARCHAR(32)  NOT NULL,
    offer_status            VARCHAR(16),
    expiration_date         TIMESTAMPTZ,
    consumer_signature_date TIMESTAMPTZ,
    provider_signature_date TIMESTAMPTZ,
    validation_result       VARCHAR(16),
    rejection_reason        VARCHAR(64),
    validation_detail       VARCHAR(1000),
    validated_at            TIMESTAMPTZ,
    last_request_action     VARCHAR(32),
    last_request_reason     VARCHAR(1000),
    last_request_by         VARCHAR(16),
    last_request_date       TIMESTAMPTZ,
    consumer_credential     TEXT,
    provider_credential     TEXT,
    received_credential     TEXT,
    decision_started_at     TIMESTAMPTZ,
    version                 BIGINT       NOT NULL DEFAULT 0,
    created_date            TIMESTAMPTZ  NOT NULL,
    last_updated_date       TIMESTAMPTZ  NOT NULL
);
CREATE UNIQUE INDEX ux_usage_contract_agreement_side ON usage_contract (contract_agreement_id, side);
CREATE INDEX ix_usage_contract_updated ON usage_contract (last_updated_date DESC, contract_negotiation_id);
CREATE INDEX ix_usage_contract_consumer_asset ON usage_contract (consumer_id, asset_id);
CREATE INDEX ix_usage_contract_establishment ON usage_contract (establishment_status, last_updated_date);

CREATE TABLE lifecycle_message (
    message_id              VARCHAR(36) PRIMARY KEY,
    contract_negotiation_id VARCHAR(128) NOT NULL,
    received_at             TIMESTAMPTZ  NOT NULL
);

-- Work after a commit: connector notifications, validations, Provider signing, email notifications (D13, D16, D41, D20).
CREATE TABLE task (
    id                      BIGSERIAL PRIMARY KEY,
    kind                    VARCHAR(32)  NOT NULL,
    contract_negotiation_id VARCHAR(128) NOT NULL,
    payload                 TEXT,
    correlation_id          VARCHAR(64),
    attempts                INT          NOT NULL DEFAULT 0,
    max_attempts            INT          NOT NULL,
    status                  VARCHAR(16)  NOT NULL,
    next_attempt_at         TIMESTAMPTZ  NOT NULL,
    locked_until            TIMESTAMPTZ,
    created_at              TIMESTAMPTZ  NOT NULL
);
CREATE INDEX ix_task_due ON task (status, next_attempt_at);

CREATE TABLE contract_clause_document (
    document_id   VARCHAR(36)  PRIMARY KEY,
    document_name VARCHAR(256) NOT NULL,
    media_type    VARCHAR(100) NOT NULL,
    hash          VARCHAR(64)  NOT NULL,
    size_bytes    BIGINT       NOT NULL,
    object_key    VARCHAR(200) NOT NULL,
    created_date  TIMESTAMPTZ  NOT NULL
);

CREATE TABLE shedlock (
    name       VARCHAR(64)  NOT NULL PRIMARY KEY,
    lock_until TIMESTAMP    NOT NULL,
    locked_at  TIMESTAMP    NOT NULL,
    locked_by  VARCHAR(255) NOT NULL
);
