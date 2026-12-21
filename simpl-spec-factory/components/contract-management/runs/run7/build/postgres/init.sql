-- One database per service (E4); passwords come from the compose environment through psql variables.
CREATE USER contract_manager WITH PASSWORD 'contract_manager';
CREATE USER contract_ui WITH PASSWORD 'contract_ui';
CREATE DATABASE contract_manager OWNER contract_manager;
CREATE DATABASE contract_ui OWNER contract_ui;
