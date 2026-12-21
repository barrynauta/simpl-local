-- The UI backend's presentation copy of the usage contract offer (D3, D9); the Contract Manager owns the offer state.
create table contract_offer (
    contract_negotiation_id varchar(128) primary key,
    human_readable          text         not null,
    hash                    varchar(64)  not null,
    status                  varchar(16)  not null,
    created_date            timestamptz  not null,
    last_updated_date       timestamptz  not null
);
create index contract_offer_status_created on contract_offer (status, created_date, contract_negotiation_id);
create index contract_offer_created on contract_offer (created_date desc);
