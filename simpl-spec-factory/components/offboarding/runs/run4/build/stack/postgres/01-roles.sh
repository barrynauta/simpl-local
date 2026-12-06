#!/bin/sh
# The application role (INSERT and SELECT only on the attempt tables, E104) and the purge role (D123).
# The schema itself is created by Flyway as the owner role.
set -eu
psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" <<EOSQL
CREATE ROLE offboarding LOGIN PASSWORD '${OFFBOARDING_APP_PASSWORD}';
CREATE ROLE offboarding_retention LOGIN PASSWORD '${OFFBOARDING_RETENTION_PASSWORD}';
GRANT CONNECT ON DATABASE ${POSTGRES_DB} TO offboarding, offboarding_retention;
REVOKE CREATE ON SCHEMA public FROM PUBLIC;
GRANT USAGE ON SCHEMA public TO offboarding, offboarding_retention;
EOSQL
