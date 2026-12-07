#!/bin/sh
# Owner role runs the migration; the application role 'offboarding' gets only the grants of V1 (E104, m27).
set -eu
psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" <<SQL
CREATE ROLE offboarding_owner LOGIN PASSWORD '${OFFBOARDING_DB_OWNER_PASSWORD}';
CREATE ROLE offboarding LOGIN PASSWORD '${OFFBOARDING_DB_PASSWORD}';
CREATE DATABASE offboarding OWNER offboarding_owner;
SQL
psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" -d offboarding <<SQL
REVOKE ALL ON SCHEMA public FROM PUBLIC;
ALTER SCHEMA public OWNER TO offboarding_owner;
GRANT USAGE ON SCHEMA public TO offboarding;
SQL
