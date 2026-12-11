#!/bin/bash
# Runs once, at the first start of an empty data directory, as the postgres administrator.
# Creates the three roles from environment variables, then replays init.sql (database and grants).
set -euo pipefail
psql -v ON_ERROR_STOP=1 -U postgres -d postgres <<SQL
CREATE ROLE offboarding_owner LOGIN NOCREATEDB NOCREATEROLE NOSUPERUSER PASSWORD '${OFFBOARDING_DB_OWNER_PASSWORD}';
CREATE ROLE offboarding LOGIN NOCREATEDB NOCREATEROLE NOSUPERUSER PASSWORD '${OFFBOARDING_DB_PASSWORD}';
CREATE ROLE offboarding_retention LOGIN NOCREATEDB NOCREATEROLE NOSUPERUSER PASSWORD '${OFFBOARDING_DB_RETENTION_PASSWORD}';
SQL
psql -v ON_ERROR_STOP=1 -U postgres -d postgres -f /stack/init.sql
