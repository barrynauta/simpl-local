-- The UI backend's presentation of the usage contract offer and its offer status copy (D3, D9).
CREATE TABLE contract_offer (
    contract_negotiation_id  VARCHAR(128) PRIMARY KEY,
    human_readable           TEXT        NOT NULL,
    hash                     CHAR(64)    NOT NULL,
    status                   VARCHAR(16) NOT NULL,
    created_date             TIMESTAMPTZ NOT NULL,
    last_updated_date        TIMESTAMPTZ NOT NULL
);

CREATE INDEX ix_contract_offer_status_created ON contract_offer (status, created_date, contract_negotiation_id);
CREATE INDEX ix_contract_offer_updated ON contract_offer (last_updated_date DESC, contract_negotiation_id);

-- Scheduler lock (ShedLock) for the offer timeout scheduler (D15, E4).
CREATE TABLE shedlock (
    name        VARCHAR(64)  PRIMARY KEY,
    lock_until  TIMESTAMPTZ  NOT NULL,
    locked_at   TIMESTAMPTZ  NOT NULL,
    locked_by   VARCHAR(255) NOT NULL
);
