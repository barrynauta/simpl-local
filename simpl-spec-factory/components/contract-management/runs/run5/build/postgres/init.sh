#!/bin/sh
# One database per service (E4, MSV-02); passwords from the environment.
set -eu
psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname postgres <<SQL
CREATE ROLE contract_manager LOGIN PASSWORD '${CM_DB_PASSWORD}';
CREATE ROLE contract_ui LOGIN PASSWORD '${UI_DB_PASSWORD}';
CREATE DATABASE contract_manager OWNER contract_manager;
CREATE DATABASE contract_ui OWNER contract_ui;
SQL
