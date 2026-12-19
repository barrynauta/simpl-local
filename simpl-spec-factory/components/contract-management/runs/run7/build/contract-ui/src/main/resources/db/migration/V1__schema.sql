-- Contract UI backend store (E4): the presentation of the usage contract offer and its copy of the offer status (D3).
CREATE TABLE contract_offer (
    contract_negotiation_id VARCHAR(128) PRIMARY KEY,
    human_readable          TEXT        NOT NULL,
    hash                    VARCHAR(64) NOT NULL,
    status                  VARCHAR(16) NOT NULL,
    version                 BIGINT      NOT NULL DEFAULT 0,
    created_date            TIMESTAMPTZ NOT NULL,
    last_updated_date       TIMESTAMPTZ NOT NULL
);
CREATE INDEX ix_contract_offer_created ON contract_offer (created_date DESC, contract_negotiation_id);
CREATE INDEX ix_contract_offer_status ON contract_offer (status, created_date);

CREATE TABLE shedlock (
    name       VARCHAR(64)  NOT NULL PRIMARY KEY,
    lock_until TIMESTAMP    NOT NULL,
    locked_at  TIMESTAMP    NOT NULL,
    locked_by  VARCHAR(255) NOT NULL
);
