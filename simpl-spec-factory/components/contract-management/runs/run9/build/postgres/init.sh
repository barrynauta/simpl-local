#!/bin/sh
# One database and one owner per service (E4, MSV-02).
set -e
psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" <<SQL
CREATE USER contract_manager WITH PASSWORD '${CM_DB_PASSWORD}';
CREATE DATABASE contract_manager OWNER contract_manager;
CREATE USER contract_ui WITH PASSWORD '${UI_DB_PASSWORD}';
CREATE DATABASE contract_ui OWNER contract_ui;
SQL
