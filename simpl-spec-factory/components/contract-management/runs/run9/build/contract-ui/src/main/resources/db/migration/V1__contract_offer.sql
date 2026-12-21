-- Contract UI backend store (E4, MSV-02): the presentation of the usage contract offer (D3, D9).
CREATE TABLE contract_offer (
    contract_negotiation_id  VARCHAR(128) PRIMARY KEY,
    human_readable           TEXT         NOT NULL,
    hash                     VARCHAR(64)  NOT NULL,
    status                   VARCHAR(16)  NOT NULL,
    created_date             TIMESTAMPTZ  NOT NULL,
    last_updated_date        TIMESTAMPTZ  NOT NULL,
    last_timeout_attempt_at  TIMESTAMPTZ,
    version                  BIGINT       NOT NULL DEFAULT 0
);
CREATE INDEX contract_offer_updated ON contract_offer (last_updated_date DESC, contract_negotiation_id);
CREATE INDEX contract_offer_open ON contract_offer (status, created_date);

CREATE TABLE shedlock (
    name        VARCHAR(64)  PRIMARY KEY,
    lock_until  TIMESTAMPTZ  NOT NULL,
    locked_at   TIMESTAMPTZ  NOT NULL,
    locked_by   VARCHAR(255) NOT NULL
);
